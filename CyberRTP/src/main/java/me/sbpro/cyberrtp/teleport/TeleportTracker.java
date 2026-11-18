package me.sbpro.cyberrtp.teleport;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import net.kyori.adventure.text.Component;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import me.sbpro.cyberrtp.CyberRTP;
import me.sbpro.cyberrtp.Messages;
import me.sbpro.cyberrtp.config.RtpDimension;

/** Countdown, movement cancelling and the final teleport. The location search runs alongside the countdown. */
public final class TeleportTracker implements Listener {
    private final CyberRTP plugin;
    private final Map<UUID, Location> menuOrigins = new HashMap<>();
    private final Map<UUID, TeleportSession> sessions = new HashMap<>();

    public TeleportTracker(CyberRTP plugin) {
        this.plugin = plugin;
    }

    /**
     * Where movement is measured from. Called when /rtp opens the menu (so moving while the menu is open
     * still counts) and before /rtp &lt;dimension&gt; (so an old menu origin isn't reused).
     */
    public void recordOrigin(Player player) {
        menuOrigins.put(player.getUniqueId(), player.getLocation().clone());
    }

    public void start(Player player, RtpDimension dimension) {
        cancel(player, false);

        if (!plugin.configManager().settings(dimension).enabled()) {
            player.sendMessage(Messages.dimensionDisabled(dimension));
            return;
        }
        if (plugin.configManager().world(dimension) == null) {
            player.sendMessage(Messages.worldNotLoaded(dimension));
            return;
        }

        Location origin = menuOrigins.remove(player.getUniqueId());
        if (origin == null) {
            origin = player.getLocation().clone();
        }

        // The safe-location search starts immediately and runs in parallel with the countdown.
        TeleportSession session = new TeleportSession(
                origin,
                plugin.configManager().countdownSeconds(),
                plugin.teleportUtility().findSafeLocation(dimension));
        sessions.put(player.getUniqueId(), session);

        session.task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> tick(player), 0L, 20L);
    }

    public void shutdown() {
        for (TeleportSession session : sessions.values()) {
            if (session.task != null) {
                session.task.cancel();
            }
        }
        sessions.clear();
        menuOrigins.clear();
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        TeleportSession session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null && hasMovedTooFar(event.getPlayer(), session)) {
            cancelForMovement(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cancel(event.getPlayer(), true);
    }

    private void tick(Player player) {
        TeleportSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }
        if (!player.isOnline()) {
            cancel(player, false);
            return;
        }
        if (hasMovedTooFar(player, session)) {
            cancelForMovement(player);
            return;
        }

        if (session.remaining > 0) {
            float pitch = 0.85F + (plugin.configManager().countdownSeconds() - session.remaining) * 0.12F;
            player.playSound(Messages.countdownSound(pitch));
            player.sendActionBar(Messages.countdownActionBar(session.remaining));
            session.remaining--;
            return;
        }

        session.task.cancel();
        player.sendActionBar(Messages.TELEPORTING_ACTION_BAR);
        session.locationFuture.thenAccept(location ->
                plugin.getServer().getScheduler().runTask(plugin, () -> complete(player, session, location)));
    }

    private void complete(Player player, TeleportSession session, Location location) {
        // Only finish if this is still the player's current session (not cancelled or replaced)
        if (!sessions.remove(player.getUniqueId(), session) || !player.isOnline()) {
            return;
        }
        if (location == null) {
            player.sendMessage(Messages.NO_SAFE_LOCATION);
            player.sendActionBar(Component.empty());
            return;
        }

        player.setFallDistance(0.0F);
        player.setNoDamageTicks(Math.max(player.getNoDamageTicks(), 60));
        player.teleportAsync(location).thenAccept(success ->
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (success) {
                        player.setFallDistance(0.0F);
                        player.sendMessage(Messages.TELEPORTED);
                    } else {
                        player.sendMessage(Messages.TELEPORT_FAILED);
                    }
                    player.sendActionBar(Component.empty());
                }));
    }

    private void cancelForMovement(Player player) {
        cancel(player, true);
        player.playSound(Messages.SOUND_CANCEL);
        player.sendMessage(Messages.CANCELLED_MOVED);
        player.sendActionBar(Component.empty());
    }

    private boolean hasMovedTooFar(Player player, TeleportSession session) {
        Location current = player.getLocation();
        double distance = plugin.configManager().moveCancelDistance();
        return !current.getWorld().equals(session.origin.getWorld())
                || session.origin.distanceSquared(current) >= distance * distance;
    }

    private void cancel(Player player, boolean clearOrigin) {
        TeleportSession session = sessions.remove(player.getUniqueId());
        if (session != null && session.task != null) {
            session.task.cancel();
        }
        if (clearOrigin) {
            menuOrigins.remove(player.getUniqueId());
        }
    }

    private static final class TeleportSession {
        private final Location origin;
        private final CompletableFuture<Location> locationFuture;
        private int remaining;
        private BukkitTask task;

        private TeleportSession(Location origin, int remaining, CompletableFuture<Location> locationFuture) {
            this.origin = origin;
            this.remaining = remaining;
            this.locationFuture = locationFuture;
        }
    }
}
