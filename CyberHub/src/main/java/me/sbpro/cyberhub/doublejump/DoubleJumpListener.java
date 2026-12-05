package me.sbpro.cyberhub.doublejump;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Double jump: tapping jump twice launches the player up and forwards.
 * Works by giving survival/adventure players "allow flight" while on the ground and
 * turning the flight toggle (double-tap jump) into a launch instead.
 */
public final class DoubleJumpListener implements Listener {

    /** Upward speed — vanilla jump is 0.42 (~1.25 blocks), this gives roughly 3.5 blocks. */
    private static final double UP_SPEED = 0.75;

    /** Forward speed added in the direction the player is looking. */
    private static final double FORWARD_SPEED = 0.6;

    /** CyberStaff staff mode gives real flight; leave those players alone. */
    private static final String STAFF_MODE_METADATA = "staffmode";

    private final Plugin plugin;

    /** Players mid double jump: their next fall damage is ignored. */
    private final Set<UUID> launched = new HashSet<>();

    public DoubleJumpListener(Plugin plugin) {
        this.plugin = plugin;

        // Covers /reload: anyone already online on the ground can double jump
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (canDoubleJump(player) && onGround(player)) player.setAllowFlight(true);
        }
    }

    /** Call from onDisable so nobody keeps flight once the plugin is gone. */
    public void disable() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (canDoubleJump(player)) {
                player.setFlying(false);
                player.setAllowFlight(false);
            }
        }
    }

    private static boolean canDoubleJump(Player player) {
        GameMode mode = player.getGameMode();
        return (mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE)
                && !player.hasMetadata(STAFF_MODE_METADATA);
    }

    /** Server-side ground check (Player#isOnGround is client-reported): anything solid under the hitbox corners. */
    private static boolean onGround(Player player) {
        Location feet = player.getLocation().subtract(0, 0.05, 0);
        for (double x = -0.3; x <= 0.3; x += 0.6) {
            for (double z = -0.3; z <= 0.3; z += 0.6) {
                if (!feet.clone().add(x, 0, z).getBlock().isPassable()) return true;
            }
        }
        return false;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (canDoubleJump(player)) player.setAllowFlight(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        launched.remove(event.getPlayer().getUniqueId());
    }

    // Double-tapped jump: cancel the flight and launch instead
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        if (!event.isFlying() || !canDoubleJump(player)) return;

        event.setCancelled(true);
        player.setFlying(false);
        player.setAllowFlight(false);

        Vector launch = player.getLocation().getDirection().setY(0);
        if (launch.lengthSquared() > 0) launch.normalize().multiply(FORWARD_SPEED);
        launch.setY(UP_SPEED);

        player.setVelocity(launch);
        player.setFallDistance(0F);
        launched.add(player.getUniqueId());

        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BREEZE_JUMP, 0.8F, 1.2F);
        player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 8, 0.3, 0.05, 0.3, 0.02);
    }

    // Landed: double jump is ready again
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (player.getAllowFlight() || !onGround(player) || !canDoubleJump(player)) return;

        player.setAllowFlight(true);

        // Fall damage (if any) lands this tick; after that, normal falls hurt again
        if (launched.contains(player.getUniqueId())) {
            Bukkit.getScheduler().runTask(plugin, () -> launched.remove(player.getUniqueId()));
        }
    }

    // No fall damage from a double jump (builders aren't covered by hub protection)
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;

        if (launched.remove(player.getUniqueId())) event.setCancelled(true);
    }
}
