package me.sbpro.cyberserverutils.clearing;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.kyori.adventure.text.Component;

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
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;

/**
 * No dropping items in the last drop-lock seconds before a clear, and a full freeze in the last freeze seconds:
 * no moving (looking around is fine), building, interacting, attacking, inventory use or picking up,
 * and frozen players can't be damaged. Commands still work. Bypass: cyber.clearlag.bypass
 * The same freeze is used in the last 5 seconds of /reboot (bypass: cyber.reboot.bypass).
 */
public final class ClearLockListener implements Listener {

    private static final long MESSAGE_COOLDOWN_MILLIS = 2000;

    private final CyberServerUtils plugin;
    private final Map<UUID, Long> lastMessage = new HashMap<>();

    public ClearLockListener(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    private boolean clearFrozen(Player player) {
        return plugin.clearManager().frozen() && !player.hasPermission(ClearManager.BYPASS_PERMISSION);
    }

    /** Frozen before an entity clear, or in the last seconds of /reboot. */
    private boolean frozen(Player player) {
        return clearFrozen(player) || plugin.reboot().frozen(player);
    }

    /** Cancels the event if the player is frozen, telling them why (at most every 2s). */
    private void blockIfFrozen(Player player, Cancellable event) {
        if (frozen(player)) {
            event.setCancelled(true);
            notify(player, plugin.reboot().frozen(player) ? Messages.REBOOT_FROZEN : Messages.FROZEN);
        }
    }

    private void notify(Player player, Component message) {
        long now = System.currentTimeMillis();
        Long last = lastMessage.get(player.getUniqueId());
        if (last == null || now - last >= MESSAGE_COOLDOWN_MILLIS) {
            lastMessage.put(player.getUniqueId(), now);
            player.sendMessage(message);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (plugin.clearManager().dropLocked() && !player.hasPermission(ClearManager.BYPASS_PERMISSION)) {
            event.setCancelled(true);
            notify(player, Messages.DROP_LOCKED);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedPosition() || !frozen(event.getPlayer())) {
            return;
        }
        // Keep the new rotation, undo the movement
        Location back = event.getFrom().clone();
        back.setYaw(event.getTo().getYaw());
        back.setPitch(event.getTo().getPitch());
        event.setTo(back);
    }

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
        if (frozen(event.getPlayer())) {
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
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        blockIfFrozen(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            blockIfFrozen(player, event);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && frozen(player)) {
            event.setCancelled(true);
        }
    }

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
        if (event.getEntity() instanceof Player player && frozen(player)) {
            event.setCancelled(true);
        }
    }
}
