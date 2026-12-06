package me.sbpro.dimensionlock.listeners;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.util.Vector;

import me.sbpro.dimensionlock.Messages;
import me.sbpro.dimensionlock.Permissions;
import me.sbpro.dimensionlock.SBProDimensionLock;
import me.sbpro.dimensionlock.dimension.Dimension;

/**
 * Stops players entering locked dimensions (portals, commands, anything that teleports), and sends anyone who
 * ends up inside one anyway back to where they were before they entered it.
 */
public final class LockListener implements Listener {

    /** Portals retry every tick while you stand in them, so only remind every few seconds. */
    private static final long MESSAGE_COOLDOWN_MS = 3000;

    private final SBProDimensionLock plugin;
    private final Map<UUID, Long> lastMessage = new HashMap<>();

    public LockListener(SBProDimensionLock plugin) {
        this.plugin = plugin;
    }

    public boolean restricted(Player player, Dimension dimension) {
        return plugin.dimensions().isLocked(dimension) && !player.hasPermission(Permissions.BYPASS);
    }

    // ------------------------------------------------------------ Entering

    // Portals (PlayerPortalEvent is a PlayerTeleportEvent), /tp, plugins, etc.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Dimension from = Dimension.of(event.getFrom().getWorld());
        Dimension to = Dimension.of(event.getTo().getWorld());
        if (to == null || to == from) return;

        Player player = event.getPlayer();
        if (!restricted(player, to)) return;

        event.setCancelled(true);
        deny(player, to);

        // Nudge them out of the portal so they aren't stuck retrying
        switch (event.getCause()) {
            case NETHER_PORTAL, END_PORTAL, END_GATEWAY -> {
                Vector back = player.getLocation().getDirection().setY(0);
                if (back.lengthSquared() > 0) back.normalize().multiply(-0.6);
                player.setVelocity(back.setY(0.4));
            }
            default -> {}
        }
    }

    // Remember where they were before entering, to send them back there if it gets locked
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleportDone(PlayerTeleportEvent event) {
        Dimension from = Dimension.of(event.getFrom().getWorld());
        Dimension to = Dimension.of(event.getTo().getWorld());
        if (to == null || to == from) return;

        plugin.returns().record(event.getPlayer(), to, event.getFrom());
    }

    // Boats/minecarts/mounts carrying a player through a portal
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityPortal(EntityPortalEvent event) {
        Location to = event.getTo();
        if (to == null) return;

        Dimension target = Dimension.of(to.getWorld());
        if (target == null || target == Dimension.of(event.getFrom().getWorld())) return;

        Player blocked = restrictedPassenger(event.getEntity(), target);
        if (blocked != null) {
            event.setCancelled(true);
            deny(blocked, target);
        }
    }

    private Player restrictedPassenger(Entity entity, Dimension target) {
        for (Entity passenger : entity.getPassengers()) {
            if (passenger instanceof Player player && restricted(player, target)) return player;
            Player nested = restrictedPassenger(passenger, target);
            if (nested != null) return nested;
        }
        return null;
    }

    private void deny(Player player, Dimension dimension) {
        long now = System.currentTimeMillis();
        Long last = lastMessage.get(player.getUniqueId());
        if (last != null && now - last < MESSAGE_COOLDOWN_MS) return;

        lastMessage.put(player.getUniqueId(), now);
        player.sendMessage(Messages.denied(dimension, plugin.dimensions().unlockAt(dimension)));
        player.playSound(Messages.SOUND_DENY);
    }

    // -------------------------------------------- Already inside (somehow)

    // Anything that skipped the teleport check (e.g. riding through a portal)
    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> check(player));
    }

    // Logged out inside a dimension that has since been locked
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.bossBars().show(player);
        Bukkit.getScheduler().runTask(plugin, () -> check(player));
    }

    // Respawn anchor / bed inside a locked dimension
    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Dimension dimension = Dimension.of(event.getRespawnLocation().getWorld());
        if (!restricted(player, dimension)) return;

        Location safe = safeLocation(player, dimension);
        if (safe != null) event.setRespawnLocation(safe);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastMessage.remove(event.getPlayer().getUniqueId());
    }

    /** Sends the player out if they're inside a dimension they can't be in. */
    public void check(Player player) {
        if (!player.isOnline()) return;

        Dimension dimension = Dimension.of(player.getWorld());
        if (restricted(player, dimension)) sendOut(player, dimension);
    }

    /** Sends everyone (without bypass) out of a dimension that was just locked. */
    public void evacuate(Dimension dimension) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (Dimension.of(player.getWorld()) == dimension && restricted(player, dimension)) {
                sendOut(player, dimension);
            }
        }
    }

    /** Evacuates every locked dimension (used on startup). */
    public void evacuateAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            check(player);
        }
    }

    private void sendOut(Player player, Dimension dimension) {
        Location target = safeLocation(player, dimension);
        if (target == null) return; // every dimension is locked: nowhere to go

        player.setFallDistance(0F);
        player.teleportAsync(target, PlayerTeleportEvent.TeleportCause.PLUGIN);
        player.sendMessage(Messages.sentBack(dimension));
        player.playSound(Messages.SOUND_DENY);
    }

    /**
     * Where to send someone out of a locked dimension: where they were before entering it, else their
     * bed/anchor, else the main world's spawn, else the spawn of any unlocked world.
     */
    private Location safeLocation(Player player, Dimension locked) {
        Location before = plugin.returns().get(player, locked);
        if (allowed(player, before)) return before;

        Location respawn = player.getRespawnLocation();
        if (allowed(player, respawn)) return respawn;

        for (World world : Bukkit.getWorlds()) {
            Dimension dimension = Dimension.of(world);
            if (dimension != null && !restricted(player, dimension)) return world.getSpawnLocation();
        }
        return null;
    }

    private boolean allowed(Player player, Location location) {
        return location != null && location.getWorld() != null && !restricted(player, Dimension.of(location.getWorld()));
    }
}
