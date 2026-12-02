package me.sbpro.cyberstaff.vanish;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Per-server vanish.
 *
 * Levels (from permissions):
 *   0 = no vanish permission (normal players)
 *   1 = cyber.staff.vanish        (moderators)
 *   2 = cyber.staff.vanish.admin  (admins)
 *
 * A viewer can see a vanished player when the viewer's level is the
 * same as or higher than the level the player vanished at.
 *
 * Vanish is not saved: it ends when the player leaves the server.
 * Rule toggles (pickup, damage, ...) are saved in vanish.yml.
 */
public final class VanishManager {

    public static final String PERMISSION_MODERATOR = "cyber.staff.vanish";
    public static final String PERMISSION_ADMIN = "cyber.staff.vanish.admin";

    /** Player metadata set while vanished, so other plugins can detect vanish without depending on CyberStaff. */
    public static final String METADATA_KEY = "vanished";

    private final CyberStaff plugin;
    private final File file;
    private final YamlConfiguration data;

    /** Vanished player -> level they vanished at. */
    private final Map<UUID, Integer> vanished = new HashMap<>();

    private BukkitTask actionBarTask;

    /** Shown while vanished (stacks with the STAFF MODE / STAFF CHAT bars). */
    private final net.kyori.adventure.bossbar.BossBar bossBar = net.kyori.adventure.bossbar.BossBar.bossBar(
            Messages.VANISH_BOSSBAR, 1f,
            net.kyori.adventure.bossbar.BossBar.Color.PURPLE,
            net.kyori.adventure.bossbar.BossBar.Overlay.PROGRESS);

    public VanishManager(CyberStaff plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "vanish.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public void start() {
        // The VANISHED boss bar is shown/hidden when vanishing; nothing to repeat.
    }

    public void shutdown() {
        if (actionBarTask != null) {
            actionBarTask.cancel();
        }

        // Reveal everyone so nobody stays hidden after a reload.
        for (UUID uuid : new ArrayList<>(vanished.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                reveal(player);
                player.hideBossBar(bossBar);
            }
        }
        vanished.clear();
    }

    // ------------------------------------------------------------ LEVELS

    public static int levelOf(Player player) {
        if (player.hasPermission(PERMISSION_ADMIN)) {
            return 2;
        }
        if (player.hasPermission(PERMISSION_MODERATOR)) {
            return 1;
        }
        return 0;
    }

    public boolean isVanished(Player player) {
        return vanished.containsKey(player.getUniqueId());
    }

    /** Players who can't unvanish right now (staff mode). */
    private java.util.function.Predicate<Player> unvanishLock = player -> false;

    public void setUnvanishLock(java.util.function.Predicate<Player> lock) {
        this.unvanishLock = lock;
    }

    /** Vanished and not allowed to unvanish (in staff mode). Settings can still be changed. */
    public boolean isLocked(Player player) {
        return isVanished(player) && unvanishLock.test(player);
    }

    /** True if the viewer is allowed to see the target. */
    public boolean canSee(Player viewer, Player target) {
        Integer level = vanished.get(target.getUniqueId());
        return level == null || viewer.equals(target) || levelOf(viewer) >= level;
    }

    public List<Player> vanishedPlayers() {
        List<Player> players = new ArrayList<>();
        for (UUID uuid : vanished.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                players.add(player);
            }
        }
        return players;
    }

    // ------------------------------------------------------------ TOGGLE

    public void vanish(Player player) {
        vanish(player, true);
    }

    /**
     * @param announce send the fake [-] leave message to players who can't see them
     *                 (false when they've only just joined and nobody saw a join message)
     */
    public void vanish(Player player, boolean announce) {
        if (isVanished(player)) {
            return;
        }

        vanished.put(player.getUniqueId(), Math.max(1, levelOf(player)));

        // Standard "vanished" flag other plugins (e.g. Cyber's /staff) can check.
        player.setMetadata(METADATA_KEY, new FixedMetadataValue(plugin, true));

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(player)) {
                continue;
            }

            if (canSee(online, player)) {
                online.sendMessage(Messages.vanishStaffNotice(player.getName(), true));
            } else {
                online.hidePlayer(plugin, player);
                if (announce && announcesJoinLeave(player)) {
                    online.sendMessage(Messages.fakeQuitMessage(player.displayName()));
                }
            }
        }

        player.setCollidable(false);
        player.setSleepingIgnored(true);
        player.showBossBar(bossBar);
    }

    public void unvanish(Player player) {
        if (!isVanished(player)) {
            return;
        }

        // Work out who could not see them before revealing.
        List<Player> hiddenFrom = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.equals(player) && !canSee(online, player)) {
                hiddenFrom.add(online);
            }
        }

        reveal(player);
        vanished.remove(player.getUniqueId());

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(player)) {
                continue;
            }

            if (hiddenFrom.contains(online)) {
                if (announcesJoinLeave(player)) {
                    online.sendMessage(Messages.fakeJoinMessage(player.displayName()));
                }
            } else {
                online.sendMessage(Messages.vanishStaffNotice(player.getName(), false));
            }
        }

        player.hideBossBar(bossBar);
    }

    /** Shows the player to everyone and restores normal collision. */
    private void reveal(Player player) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.equals(player)) {
                online.showPlayer(plugin, player);
            }
        }
        player.setCollidable(true);
        player.setSleepingIgnored(false);
        player.removeMetadata(METADATA_KEY, plugin);
        player.hideBossBar(bossBar);
    }

    /** Hides every vanished player the joining player is not allowed to see. */
    public void applyTo(Player joining) {
        for (UUID uuid : vanished.keySet()) {
            Player target = Bukkit.getPlayer(uuid);
            if (target != null && !canSee(joining, target)) {
                joining.hidePlayer(plugin, target);
            }
        }
    }

    /** Vanish ends when the player leaves this server. */
    public void handleQuit(Player player) {
        vanished.remove(player.getUniqueId());
        player.removeMetadata(METADATA_KEY, plugin);
    }

    /** Fake join/leave messages only show for players whose real ones show (Cyber plugin). */
    private static boolean announcesJoinLeave(Player player) {
        return player.hasPermission("cyber.announcejoinleave");
    }

    // ------------------------------------------------------------- RULES

    public boolean rule(Player player, VanishRule rule) {
        return data.getBoolean(player.getUniqueId() + "." + rule.id(), rule.defaultValue());
    }

    public void setRule(Player player, VanishRule rule, boolean value) {
        data.set(player.getUniqueId() + "." + rule.id(), value);
        try {
            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save vanish.yml: " + exception.getMessage());
        }
    }

    /** Puts every rule back to its default for this player. */
    public void resetRules(Player player) {
        data.set(player.getUniqueId().toString(), null);
        try {
            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save vanish.yml: " + exception.getMessage());
        }
    }

    /** True if the player is vanished and the rule is turned off for them. */
    public boolean blocks(Player player, VanishRule rule) {
        return isVanished(player) && !rule(player, rule);
    }
}
