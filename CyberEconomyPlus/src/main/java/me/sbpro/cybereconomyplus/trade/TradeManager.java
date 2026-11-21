package me.sbpro.cybereconomyplus.trade;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import me.sbpro.cybereconomyplus.CyberEconomyPlus;
import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.Settings;

/** Open trades, pending requests and who has trade requests turned off (saved in tradetoggles.yml, toggled in /settings). */
public final class TradeManager {

    private final CyberEconomyPlus plugin;
    private final Map<UUID, Trade> trades = new HashMap<>();
    private final List<TradeRequest> requests = new ArrayList<>();

    private final File toggleFile;
    private final Set<UUID> disabled = new HashSet<>();

    public TradeManager(CyberEconomyPlus plugin) {
        this.plugin = plugin;
        this.toggleFile = new File(plugin.getDataFolder(), "tradetoggles.yml");

        YamlConfiguration data = YamlConfiguration.loadConfiguration(toggleFile);
        for (String id : data.getStringList("Disabled")) {
            try {
                disabled.add(UUID.fromString(id));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    /** Every second: tick countdowns and expire old requests. */
    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Trade trade : new HashSet<>(trades.values())) trade.tick();
            expireRequests();
        }, 20L, 20L);
    }

    public CyberEconomyPlus plugin() {
        return plugin;
    }

    public Trade trade(Player player) {
        return trades.get(player.getUniqueId());
    }

    public boolean isTrading(Player player) {
        return trades.containsKey(player.getUniqueId());
    }

    void remove(Trade trade) {
        trades.values().removeIf(open -> open == trade);
    }

    public void abortAll() {
        for (Trade trade : new HashSet<>(trades.values())) trade.abort(null);
    }

    // =============================================================
    // Requests
    // =============================================================

    /** /trade <player>: sends a request, or starts the trade if the target already asked you. */
    public void request(Player sender, Player target) {
        if (sender.equals(target)) {
            fail(sender, Messages.TRADE_SELF);
            return;
        }
        if (disabled.contains(sender.getUniqueId())) {
            fail(sender, Messages.TRADE_YOU_DISABLED);
            return;
        }
        if (disabled.contains(target.getUniqueId())) {
            fail(sender, Messages.tradeTargetDisabled(target.getName()));
            return;
        }
        if (isTrading(sender)) {
            fail(sender, Messages.TRADE_YOU_BUSY);
            return;
        }
        if (isTrading(target)) {
            fail(sender, Messages.tradeTargetBusy(target.getName()));
            return;
        }
        if (!gamemodeAllowed(sender, target)) return;

        // They already asked us: start trading
        if (find(target.getUniqueId(), sender.getUniqueId()) != null) {
            startTrade(target, sender);
            return;
        }

        if (find(sender.getUniqueId(), target.getUniqueId()) != null) {
            fail(sender, Messages.tradeAlreadySent(target.getName()));
            return;
        }

        requests.add(new TradeRequest(sender.getUniqueId(), target.getUniqueId(), System.currentTimeMillis()));
        sender.sendMessage(Messages.tradeRequestSent(target.getName(), expireSeconds()));
        target.sendMessage(Messages.tradeRequestReceived(sender.getName()));
        sender.playSound(Messages.SOUND_REQUEST);
        target.playSound(Messages.SOUND_REQUEST);
    }

    /** /trade accept <player> */
    public void accept(Player player, Player requester) {
        if (find(requester.getUniqueId(), player.getUniqueId()) == null) {
            fail(player, Messages.tradeNoRequest(requester.getName()));
            return;
        }
        if (isTrading(player)) {
            fail(player, Messages.TRADE_YOU_BUSY);
            return;
        }
        if (isTrading(requester)) {
            fail(player, Messages.tradeTargetBusy(requester.getName()));
            return;
        }
        if (!gamemodeAllowed(player, requester)) return;
        startTrade(requester, player);
    }

    /** disallowed-gamemodes: tells the player and returns false if either of them is in one. */
    private static boolean gamemodeAllowed(Player player, Player other) {
        if (Settings.TRADE_DISALLOWED_GAMEMODES.contains(player.getGameMode())) {
            fail(player, Messages.TRADE_YOU_GAMEMODE);
            return false;
        }
        if (Settings.TRADE_DISALLOWED_GAMEMODES.contains(other.getGameMode())) {
            fail(player, Messages.tradeTargetGamemode(other.getName()));
            return false;
        }
        return true;
    }

    /** /trade deny <player> */
    public void deny(Player player, Player requester) {
        TradeRequest request = find(requester.getUniqueId(), player.getUniqueId());
        if (request == null) {
            fail(player, Messages.tradeNoRequest(requester.getName()));
            return;
        }
        requests.remove(request);
        player.sendMessage(Messages.tradeDenied(requester.getName()));
        requester.sendMessage(Messages.tradeWasDenied(player.getName()));
        requester.playSound(Messages.SOUND_ERROR);
    }

    /** Used by CyberSurvival's /settings. */
    public boolean isTradeDisabled(Player player) {
        return disabled.contains(player.getUniqueId());
    }

    /** Toggles trade requests (from CyberSurvival's /settings). Returns true if they are now enabled. */
    public boolean toggle(Player player) {
        UUID id = player.getUniqueId();
        boolean enabled = disabled.remove(id);
        if (!enabled) {
            disabled.add(id);
            requests.removeIf(request -> request.receiver().equals(id));
        }
        save();
        return enabled;
    }

    private void startTrade(Player first, Player second) {
        requests.removeIf(request -> request.involves(first.getUniqueId()) && request.involves(second.getUniqueId()));

        Trade trade = new Trade(this, first, second);
        trades.put(first.getUniqueId(), trade);
        trades.put(second.getUniqueId(), trade);
        trade.open();
    }

    private TradeRequest find(UUID sender, UUID receiver) {
        long expireMillis = expireSeconds() * 1000L;
        long now = System.currentTimeMillis();
        for (TradeRequest request : requests) {
            if (request.sender().equals(sender) && request.receiver().equals(receiver)
                    && now - request.time() <= expireMillis) {
                return request;
            }
        }
        return null;
    }

    private void expireRequests() {
        long expireMillis = expireSeconds() * 1000L;
        long now = System.currentTimeMillis();

        Iterator<TradeRequest> iterator = requests.iterator();
        while (iterator.hasNext()) {
            TradeRequest request = iterator.next();
            if (now - request.time() <= expireMillis) continue;

            iterator.remove();
            Player sender = Bukkit.getPlayer(request.sender());
            Player receiver = Bukkit.getPlayer(request.receiver());
            if (sender != null && receiver != null) sender.sendMessage(Messages.tradeRequestExpired(receiver.getName()));
        }
    }

    /** Player left: cancel their trade and requests. */
    public void quit(Player player) {
        Trade trade = trade(player);
        if (trade != null) trade.abort(player);
        requests.removeIf(request -> request.involves(player.getUniqueId()));
    }

    private static int expireSeconds() {
        return Settings.TRADE_REQUEST_EXPIRE_SECONDS;
    }

    private static void fail(Player player, net.kyori.adventure.text.Component message) {
        player.sendMessage(message);
        player.playSound(Messages.SOUND_ERROR);
    }

    public void save() {
        YamlConfiguration data = new YamlConfiguration();
        data.set("Disabled", disabled.stream().map(UUID::toString).toList());
        try {
            plugin.getDataFolder().mkdirs();
            data.save(toggleFile);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save tradetoggles.yml: " + exception.getMessage());
        }
    }
}
