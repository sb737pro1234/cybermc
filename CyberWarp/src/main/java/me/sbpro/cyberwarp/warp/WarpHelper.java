package me.sbpro.cyberwarp.warp;

import me.sbpro.cyberwarp.CyberWarp;
import me.sbpro.cyberwarp.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Warp locations (stored in config.yml under the warp name) and the countdown teleport.
 * One countdown per player; moving to another block cancels it.
 */
public final class WarpHelper implements Listener {

    private static final int COUNTDOWN_SECONDS = 5;

    private final CyberWarp plugin;
    private final Map<UUID, BukkitRunnable> teleportTasks = new HashMap<>();

    public WarpHelper(CyberWarp plugin) {
        this.plugin = plugin;
    }

    /** Starts the countdown teleport to a configured warp, replacing any running one. */
    public void teleport(Player player, String warpName) {
        Location location = plugin.getConfig().getLocation(warpName);
        if (location == null) {
            player.sendMessage(Messages.warpLocationNotSet(warpName));
            return;
        }

        cancelTeleport(player);
        player.sendMessage(Messages.teleportingToWarp(warpName));

        BukkitRunnable task = new BukkitRunnable() {
            int countdown = COUNTDOWN_SECONDS;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancelTeleport(player);
                    return;
                }
                if (countdown <= 0) {
                    teleportTasks.remove(player.getUniqueId());
                    cancel();
                    finishTeleport(player, location, warpName);
                    return;
                }
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1.0f, 1.0f);
                player.sendActionBar(Messages.teleportCountdown(countdown));
                countdown--;
            }
        };

        teleportTasks.put(player.getUniqueId(), task);
        task.runTaskTimer(plugin, 0L, 20L);
    }

    private void finishTeleport(Player player, Location location, String warpName) {
        player.teleport(location);
        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
        player.sendActionBar(Component.empty());
        player.sendMessage(Messages.teleportedToWarp(warpName));
    }

    /** Moving to another block (looking around does not count) cancels a running countdown. */
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!teleportTasks.containsKey(player.getUniqueId())) {
            return;
        }
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }

        player.sendActionBar(Component.empty());
        player.sendMessage(Messages.TELEPORT_CANCELLED_MOVED);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 1f);
        cancelTeleport(player);
    }

    /** Cancels a player's running countdown, if any, and clears the action bar. */
    public void cancelTeleport(Player player) {
        BukkitRunnable task = teleportTasks.remove(player.getUniqueId());
        if (task != null) {
            task.cancel();
        }
        player.sendActionBar(Component.empty());
    }

    /** Cancels every running countdown (plugin disable). */
    public void shutdown() {
        teleportTasks.values().forEach(BukkitRunnable::cancel);
        teleportTasks.clear();
    }

    public void setWarp(String warpName, Location location) {
        plugin.getConfig().set(warpName, location);
        plugin.saveConfig();
    }
}
