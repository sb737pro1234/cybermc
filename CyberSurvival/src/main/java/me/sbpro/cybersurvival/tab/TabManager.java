package me.sbpro.cybersurvival.tab;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.destroystokyo.paper.profile.ProfileProperty;
import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import me.sbpro.cybersurvival.CyberSurvival;

/**
 * Tab list (header/footer, names, sorting, layout), nametags and the sidebar scoreboard, from tab.yml
 * (names are hardcoded in TabNames).
 * Replaces the TAB plugin. Everything refreshes once a second (and straight after joins and gamemode changes).
 */
public final class TabManager implements Listener {

    private final CyberSurvival plugin;
    private final TabLayout layout = new TabLayout();
    private final Map<UUID, Sidebar> sidebars = new HashMap<>();
    private TabConfig config;
    private BukkitTask task;
    private boolean refreshQueued;

    public TabManager(CyberSurvival plugin) {
        this.plugin = plugin;
    }

    public void start() {
        config = TabConfig.load(plugin);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::refresh, 1L, 20L);
    }

    /** Re-reads tab.yml. Turning the layout off puts the normal tab list back straight away. */
    public void reload() {
        config = TabConfig.load(plugin);
        if (!config.layoutEnabled()) {
            for (Player player : Bukkit.getOnlinePlayers()) layout.clear(player);
        }
        refresh();
    }

    /** Puts the normal tab list, nametags and vanilla scoreboard back (plugin disabling). */
    public void stop() {
        if (task != null) task.cancel();
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            layout.clear(viewer);
            for (Player target : Bukkit.getOnlinePlayers()) viewer.listPlayer(target);
            Sidebar sidebar = sidebars.get(viewer.getUniqueId());
            if (sidebar != null && sidebar.isShown(viewer)) {
                viewer.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            }
        }
        sidebars.clear();
    }

    /** Called by /settings after the player's scoreboard toggle changes. */
    public void refreshSoon() {
        if (refreshQueued) return;
        refreshQueued = true;
        Bukkit.getScheduler().runTask(plugin, () -> {
            refreshQueued = false;
            refresh();
        });
    }

    // =============================================================
    // Refresh
    // =============================================================

    private void refresh() {
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (online.isEmpty()) return;

        // Work out each player's names, sort value, skin and ping once
        Map<UUID, Double> sortValues = new HashMap<>();
        Map<UUID, TabNames.Names> names = new HashMap<>();
        Map<UUID, TabLayout.Shown> shown = new HashMap<>();
        Set<String> onlineNames = new HashSet<>();
        for (Player player : online) {
            TabNames.Names playerNames = TabNames.of(player);
            names.put(player.getUniqueId(), playerNames);
            onlineNames.add(player.getName());
            sortValues.put(player.getUniqueId(), number(TabText.plain(player, config.sortBy())));
            shown.put(player.getUniqueId(), new TabLayout.Shown(player.getUniqueId(), skin(player),
                    playerNames.tabName(), player.getPing()));
        }
        online.sort(Comparator.<Player>comparingDouble(player -> -sortValues.get(player.getUniqueId()))
                .thenComparing(Player::getName));

        if (!config.layoutEnabled()) {
            applyNormalTabList(online, shown);
        }

        for (Player viewer : online) {
            viewer.sendPlayerListHeaderAndFooter(lines(viewer, config.header()), lines(viewer, config.footer()));

            List<Player> visible = online.stream().filter(target -> target == viewer || viewer.canSee(target)).toList();
            if (config.layoutEnabled()) {
                for (Player target : visible) {
                    if (viewer.isListed(target)) viewer.unlistPlayer(target);
                }
                layout.update(viewer, visible, shown, config.groups());
            } else {
                for (Player target : visible) {
                    if (!viewer.isListed(target)) viewer.listPlayer(target);
                    // Spectators show as survival for everyone else (no grey name, not moved to the bottom)
                    if (target != viewer && target.getGameMode() == GameMode.SPECTATOR) {
                        TabPackets.showAsSurvival(viewer, target);
                    }
                }
            }

            Sidebar board = sidebars.computeIfAbsent(viewer.getUniqueId(), uuid -> new Sidebar());
            board.show(viewer);
            for (Player target : online) board.nametag(target, names.get(target.getUniqueId()));
            board.removeNametagsExcept(onlineNames);
            updateSidebar(viewer, board);
        }
    }

    /** Layout off: real entries with the configured name, in sort order. */
    private void applyNormalTabList(List<Player> sorted, Map<UUID, TabLayout.Shown> shown) {
        for (int index = 0; index < sorted.size(); index++) {
            Player player = sorted.get(index);
            Component name = shown.get(player.getUniqueId()).name();
            if (!name.equals(player.playerListName())) player.playerListName(name);
            int order = sorted.size() - index;
            if (player.getPlayerListOrder() != order) player.setPlayerListOrder(order);
        }
    }

    /** Shows or hides the sidebar on the player's own board (tab.yml switch + their /settings choice). */
    private void updateSidebar(Player player, Sidebar board) {
        boolean wanted = config.scoreboardEnabled()
                && plugin.getScoreboardManager().isScoreboardEnabled(player.getUniqueId());
        if (!wanted) {
            board.hideSidebar();
            return;
        }

        List<Component> lines = new ArrayList<>(config.scoreboardLines().size());
        for (String line : config.scoreboardLines()) lines.add(TabText.render(player, line));
        board.sidebar(TabText.render(player, config.scoreboardTitle()), lines);
    }

    private static Component lines(Player player, List<String> lines) {
        Component result = Component.empty();
        for (int index = 0; index < lines.size(); index++) {
            if (index > 0) result = result.append(Component.newline());
            result = result.append(TabText.render(player, lines.get(index)));
        }
        return result;
    }

    private static TabPackets.Skin skin(Player player) {
        for (ProfileProperty property : player.getPlayerProfile().getProperties()) {
            if (property.getName().equals("textures")) {
                return new TabPackets.Skin(property.getValue(), property.getSignature());
            }
        }
        return null;
    }

    /** The sort-by value as a number (anything that isn't one counts as 0). */
    private static double number(String text) {
        try {
            return Double.parseDouble(text.replace(",", "").trim());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    // =============================================================
    // Events
    // =============================================================

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        refreshSoon();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        refreshSoon();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        layout.forget(event.getPlayer().getUniqueId());
        sidebars.remove(event.getPlayer().getUniqueId());
        refreshSoon();
    }
}
