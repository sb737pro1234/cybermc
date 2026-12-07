package me.sbpro.cyberevents.warzone;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.papermc.paper.event.entity.EntityMoveEvent;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.util.Vector;

import me.sbpro.cyberevents.CyberEvents;
import me.sbpro.cyberevents.Messages;

/**
 * Stops combat-tagged players getting into the safe zone: walking/flying in bounces them back off the glass wall,
 * riding in bounces the mount/boat/minecart back, and teleports (ender pearls, chorus fruit, commands) are refused.
 */
public final class SafeZoneListener implements Listener {

    /** Bouncing can fire several times a second, so only send the chat message every few seconds. */
    private static final long MESSAGE_COOLDOWN_MS = 3000;
    private static final double BOUNCE_STRENGTH = 0.8;
    private static final double BOUNCE_UP = 0.4;

    private final CyberEvents plugin;
    private final Map<UUID, Long> lastMessage = new HashMap<>();

    public SafeZoneListener(CyberEvents plugin) {
        this.plugin = plugin;
    }

    /** True if this move goes from outside the zone to inside it. */
    private SafeZone entering(Location from, Location to) {
        SafeZone zone = plugin.safeZones().zone();
        if (zone == null || to == null || !zone.contains(to) || zone.contains(from)) return null;
        return zone;
    }

    // ------------------------------------------------------------ Walking / flying / swimming in

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) return;

        SafeZone zone = entering(event.getFrom(), event.getTo());
        if (zone == null) return;

        Player player = event.getPlayer();
        if (!plugin.combat().isRestricted(player)) return;

        // Keep where they were looking, but put them back where they came from and bounce them off the wall
        Location back = event.getFrom().clone();
        back.setYaw(event.getTo().getYaw());
        back.setPitch(event.getTo().getPitch());
        event.setTo(back);

        pushLater(player, bounce(zone, back));
        bounced(player);
    }

    // ------------------------------------------------------------ Riding in

    // Horses, pigs, striders, camels... (anything alive)
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMountMove(EntityMoveEvent event) {
        if (!event.hasChangedBlock()) return;

        LivingEntity mount = event.getEntity();
        Player rider = restrictedRider(mount);
        if (rider == null) return;

        SafeZone zone = entering(event.getFrom(), event.getTo());
        if (zone == null) return;

        event.setCancelled(true);
        pushLater(mount, bounce(zone, event.getFrom()));
        bounced(rider);
    }

    // Boats and minecarts (this event can't be cancelled, so move it back by hand)
    @EventHandler(priority = EventPriority.HIGH)
    public void onVehicleMove(VehicleMoveEvent event) {
        Vehicle vehicle = event.getVehicle();
        if (vehicle instanceof LivingEntity) return; // handled above

        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getBlockX() == to.getBlockX() && from.getBlockZ() == to.getBlockZ()) return;

        Player rider = restrictedRider(vehicle);
        if (rider == null) return;

        SafeZone zone = entering(from, to);
        if (zone == null) return;

        Location back = from.clone();
        back.setYaw(to.getYaw());
        back.setPitch(to.getPitch());
        vehicle.teleport(back); // passengers stay on (RETAIN_PASSENGERS is now the default)
        pushLater(vehicle, bounce(zone, back));
        bounced(rider);
    }

    private Player restrictedRider(Entity vehicle) {
        for (Entity passenger : vehicle.getPassengers()) {
            if (passenger instanceof Player player && plugin.combat().isRestricted(player)) return player;
        }
        return null;
    }

    // ------------------------------------------------------------ Teleporting in

    // Ender pearls, chorus fruit, /spawn, /home, /warp, /tpa... anything that teleports
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (entering(event.getFrom(), event.getTo()) == null) return;

        Player player = event.getPlayer();
        if (!plugin.combat().isRestricted(player)) return;

        event.setCancelled(true);
        player.sendMessage(Messages.CANT_TELEPORT);
        player.playSound(Messages.SOUND_DENY);
    }

    // ------------------------------------------------------------ Helpers

    /**
     * Moving them back sends a position correction, which wipes any velocity set in the same tick, so push them a
     * tick later instead.
     */
    private void pushLater(Entity entity, Vector push) {
        entity.getScheduler().run(plugin, task -> {
            if (entity.isValid()) entity.setVelocity(push);
        }, null);
    }

    private static Vector bounce(SafeZone zone, Location at) {
        return zone.outward(at).multiply(BOUNCE_STRENGTH).setY(BOUNCE_UP);
    }

    private void bounced(Player player) {
        player.playSound(Messages.SOUND_BOUNCE);

        long now = System.currentTimeMillis();
        Long last = lastMessage.get(player.getUniqueId());
        if (last == null || now - last >= MESSAGE_COOLDOWN_MS) {
            lastMessage.put(player.getUniqueId(), now);
            player.sendMessage(Messages.CANT_ENTER);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastMessage.remove(event.getPlayer().getUniqueId());
    }
}
