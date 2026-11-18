package me.sbpro.cyberrewards.dailylogin;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

import me.sbpro.cyberrewards.Messages;

/**
 * Handles calendar clicks, tells players on join when today's reward is waiting,
 * reminds them every 15 minutes until they claim it, and checks every minute whether midnight has passed.
 */
public final class DailyLoginListener implements Listener {

    /** How often to check for midnight, in ticks. */
    private static final long CHECK_INTERVAL = 20L * 60;

    /** How often players who haven't claimed today's reward are reminded, in ticks. */
    private static final long REMIND_INTERVAL = 20L * 60 * 15;

    /** Delay before the join reminder, so it isn't lost in other join messages. */
    private static final long JOIN_DELAY = 20L * 3;

    private final Plugin plugin;
    private final DailyLoginClaimer claimer;
    private final DailyLoginManager login;
    private final DailyRewardManager rewards;

    public DailyLoginListener(Plugin plugin, DailyLoginClaimer claimer, DailyLoginManager login, DailyRewardManager rewards) {
        this.plugin = plugin;
        this.claimer = claimer;
        this.login = login;
        this.rewards = rewards;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::checkRollover, CHECK_INTERVAL, CHECK_INTERVAL);
        Bukkit.getScheduler().runTaskTimer(plugin, this::remindAll, REMIND_INTERVAL, REMIND_INTERVAL);
    }

    /** Reminds everyone who still hasn't claimed today's reward. */
    private void remindAll() {
        Bukkit.getOnlinePlayers().forEach(this::remind);
    }

    /** Moves the calendar on if midnight has passed, then redraws open calendars and reminds players. Returns true if the day changed. */
    public boolean checkRollover() {
        if (!login.checkRollover()) return false;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof DailyLoginMenuHolder menu) {
                menu.render();
            }
            remind(player);
        }
        return true;
    }

    private void remind(Player player) {
        if (!player.hasPermission("cyber.rewards.dailylogin") || !claimer.canClaimToday(player)) return;

        player.sendMessage(Messages.rewardWaiting(login.currentDay()));
        player.playSound(Messages.SOUND_AVAILABLE);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) remind(player);
        }, JOIN_DELAY);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof DailyLoginMenuHolder menu)) return;

        // Nothing in the menu (or your own inventory while it's open) can be moved
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getInventory()) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int day = DailyLoginMenuHolder.day(event.getSlot(), rewards.dayCount());
        if (day < 1) return;

        // Midnight may have passed since the last minute check
        if (checkRollover()) return;

        claimer.claim(player, day);
        menu.render();
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof DailyLoginMenuHolder) {
            event.setCancelled(true);
        }
    }
}
