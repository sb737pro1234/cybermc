package me.sbpro.cyberstaff.freeze;

import me.sbpro.cyberstaff.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Blocks every action of frozen players. See {@link FreezeManager}. */
public final class FreezeListener implements Listener {

    private static final long MESSAGE_COOLDOWN_MILLIS = 2000;

    private final FreezeManager freeze;
    private final Map<UUID, Long> lastMessage = new HashMap<>();

    public FreezeListener(FreezeManager freeze) {
        this.freeze = freeze;
    }

    /** Cancels the event if the player is frozen, telling them why (at most every 2s). */
    private void blockIfFrozen(Player player, Cancellable event) {
        if (freeze.isFrozen(player)) {
            event.setCancelled(true);
            long now = System.currentTimeMillis();
            Long last = lastMessage.get(player.getUniqueId());
            if (last == null || now - last >= MESSAGE_COOLDOWN_MILLIS) {
                lastMessage.put(player.getUniqueId(), now);
                player.sendMessage(Messages.FREEZE_BLOCKED);
            }
        }
    }

    // ------------------------------------------------------------ movement

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedPosition() || !freeze.isFrozen(event.getPlayer())) {
            return;
        }
        // Keep the new rotation, undo the movement
        Location back = event.getFrom().clone();
        back.setYaw(event.getTo().getYaw());
        back.setPitch(event.getTo().getPitch());
        event.setTo(back);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        // Undoing a move in onMove makes the server teleport them back a short way; that must go through,
        // otherwise cancelling it lets them walk off. Only real teleports (commands, pearls, portals...) are blocked.
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getWorld().equals(to.getWorld()) && from.distanceSquared(to) <= 4) {
            return;
        }
        blockIfFrozen(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onFlight(PlayerToggleFlightEvent event) {
        if (freeze.isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onVehicleEnter(VehicleEnterEvent event) {
        if (event.getEntered() instanceof Player player) {
            blockIfFrozen(player, event);
        }
    }

    // ------------------------------------------------------------ blocks / interaction

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        blockIfFrozen(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        blockIfFrozen(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        if (freeze.isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        blockIfFrozen(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        blockIfFrozen(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onProjectile(ProjectileLaunchEvent event) {
        if (event.getEntity().getShooter() instanceof Player player && freeze.isFrozen(player)) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------ items / inventory

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        blockIfFrozen(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && freeze.isFrozen(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        blockIfFrozen(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player) {
            blockIfFrozen(player, event);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            blockIfFrozen(player, event);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            blockIfFrozen(player, event);
        }
    }

    // ------------------------------------------------------------ combat / damage

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        Player attacker = null;
        if (event.getDamager() instanceof Player player) {
            attacker = player;
        } else if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            attacker = shooter;
        }
        if (attacker != null) {
            blockIfFrozen(attacker, event);
        }
    }

    /** Frozen players can't move away, so they can't be hurt either. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && freeze.isFrozen(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player && freeze.isFrozen(player)) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------ commands

    /** Staff can still use commands (so they can unfreeze); everyone else can only chat. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission("cyber.staff")) {
            blockIfFrozen(player, event);
        }
    }

    // ------------------------------------------------------------ join / quit

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (freeze.isFrozen(player)) {
            player.leaveVehicle();
            freeze.refreshTitle(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        lastMessage.remove(player.getUniqueId());
        if (!freeze.isFrozen(player)) {
            return;
        }
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (!staff.equals(player) && staff.hasPermission(FreezeManager.PERMISSION)) {
                staff.sendMessage(Messages.freezeLoggedOut(player.getName()));
            }
        }
    }
}
