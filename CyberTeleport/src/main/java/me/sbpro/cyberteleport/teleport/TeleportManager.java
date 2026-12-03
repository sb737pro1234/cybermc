package me.sbpro.cyberteleport.teleport;

import me.sbpro.cyberteleport.Messages;
import me.sbpro.cyberteleport.gui.ConfirmationMenu;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Countdown teleports (length from {@link TeleportTimeResolver}, 0 = instant) and admin confirmations.
 * One countdown per player; a new one replaces the old. The "message player" gets the countdown,
 * sounds and result messages (usually the player being teleported).
 */
public final class TeleportManager {

    private final JavaPlugin plugin;
    private final Map<UUID, TeleportTask> activeTeleports = new HashMap<>();

    public TeleportManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    // ==========================================
    // Starting
    // ==========================================

    /** Teleports straight away, cancelling any countdown. */
    public void instantTeleport(Player player, Location destination, Player messagePlayer) {
        cancelTeleport(player, false);
        if (player.isOnline()) {
            player.teleport(destination);
            sendSuccess(messagePlayer);
        }
    }

    public void startTeleport(Player player, Location destination) {
        startTeleport(player, destination, player);
    }

    public void startTeleport(Player player, Supplier<Location> destinationSupplier) {
        startTeleport(player, destinationSupplier, player);
    }

    public void startTeleport(Player player, Location destination, Player messagePlayer) {
        startTeleport(player, destination::clone, messagePlayer);
    }

    /**
     * Starts a countdown teleport. The destination is only looked up when the countdown ends
     * (so it follows a moving target); a null destination cancels the teleport.
     */
    public void startTeleport(Player player, Supplier<Location> destinationSupplier, Player messagePlayer) {
        cancelTeleport(player, false);

        int seconds = TeleportTimeResolver.getTeleportTime(player);
        if (seconds <= 0) {
            Location destination = destinationSupplier.get();
            if (destination != null) {
                completeTeleport(player, destination, messagePlayer);
            }
            return;
        }

        TeleportTask teleportTask = new TeleportTask(player, destinationSupplier, seconds, messagePlayer);
        activeTeleports.put(player.getUniqueId(), teleportTask);
        teleportTask.start();
    }

    public void requestAdminTeleport(Player sender, Player teleportedPlayer, Location destination, String action) {
        ConfirmationMenu.open(sender, action, new AdminTeleportAction(this, teleportedPlayer, destination, sender));
    }

    public void requestAdminTeleportMultiple(Player sender, List<Player> players, Location destination, String action) {
        ConfirmationMenu.open(sender, action, new MultiTeleportAction(this, players, destination, sender));
    }

    // ==========================================
    // Cancelling
    // ==========================================

    /** Cancels a countdown; the message (if wanted) goes to the player being teleported. */
    public void cancelTeleport(Player player, boolean sendMessage) {
        TeleportTask teleportTask = activeTeleports.remove(player.getUniqueId());
        if (teleportTask == null) {
            return;
        }
        teleportTask.cancel();
        if (sendMessage && player.isOnline()) {
            player.sendMessage(Messages.teleportCancelled());
        }
    }

    public void cancelForMovement(Player player) {
        cancelAndNotify(player, Messages.teleportCancelledMovement());
    }

    public void cancelForDamage(Player player) {
        cancelAndNotify(player, Messages.teleportCancelled());
    }

    public void cancelForWorldChange(Player player) {
        cancelAndNotify(player, Messages.teleportCancelled());
    }

    /** Cancels a countdown and tells its message player. */
    private void cancelAndNotify(Player player, Component message) {
        TeleportTask teleportTask = activeTeleports.remove(player.getUniqueId());
        if (teleportTask == null) {
            return;
        }
        teleportTask.cancel();
        sendIfOnline(teleportTask.messagePlayer, message);
    }

    /** Silently drops a player's countdown (quit). */
    public void cleanup(Player player) {
        TeleportTask teleportTask = activeTeleports.remove(player.getUniqueId());
        if (teleportTask != null) {
            teleportTask.cancel();
        }
    }

    public boolean hasActiveTeleport(Player player) {
        return activeTeleports.containsKey(player.getUniqueId());
    }

    // ==========================================
    // Finishing
    // ==========================================

    private void completeTeleport(Player player, Location destination, Player messagePlayer) {
        if (!player.isOnline()) {
            cleanup(player);
            return;
        }
        player.teleport(destination);
        sendSuccess(messagePlayer);
    }

    private static void sendSuccess(Player messagePlayer) {
        if (messagePlayer != null && messagePlayer.isOnline()) {
            messagePlayer.sendMessage(Messages.teleportSuccessful());
            messagePlayer.playSound(messagePlayer.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
        }
    }

    private static void sendIfOnline(Player player, Component message) {
        if (player != null && player.isOnline()) {
            player.sendMessage(message);
        }
    }

    /** One running countdown: shows "teleporting in N" every second, then teleports. */
    private final class TeleportTask {

        private final Player player;
        private final Supplier<Location> destinationSupplier;
        private final Player messagePlayer;
        private int remainingSeconds;
        private BukkitTask task;

        private TeleportTask(Player player, Supplier<Location> destinationSupplier, int remainingSeconds,
                             Player messagePlayer) {
            this.player = player;
            this.destinationSupplier = destinationSupplier;
            this.remainingSeconds = remainingSeconds;
            this.messagePlayer = messagePlayer;
        }

        private void start() {
            task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 0L, 20L);
        }

        private void tick() {
            if (!player.isOnline()) {
                cleanup(player);
                return;
            }
            if (remainingSeconds <= 0) {
                finish();
                return;
            }
            if (messagePlayer != null && messagePlayer.isOnline()) {
                messagePlayer.sendActionBar(Messages.teleportingIn(remainingSeconds));
                messagePlayer.playSound(messagePlayer.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.5f);
            }
            remainingSeconds--;
        }

        private void finish() {
            activeTeleports.remove(player.getUniqueId());
            cancel();

            Location destination = destinationSupplier.get();
            if (destination == null) {
                sendIfOnline(messagePlayer, Messages.teleportCancelled());
                return;
            }
            completeTeleport(player, destination, messagePlayer);
        }

        private void cancel() {
            if (task != null) {
                task.cancel();
            }
        }
    }
}
