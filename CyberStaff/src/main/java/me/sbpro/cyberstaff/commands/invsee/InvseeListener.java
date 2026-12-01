package me.sbpro.cyberstaff.commands.invsee;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Keeps open /invsee menus in sync with the target every tick, makes them view only for staff
 * without cyber.staff.invsee.modify, and stops the filler panes being moved.
 */
public final class InvseeListener implements Listener {

    private BukkitTask syncTask;

    public void start(Plugin plugin) {
        syncTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (viewer.getOpenInventory().getTopInventory().getHolder(false) instanceof InvseeHolder holder
                        && !holder.sync()) {
                    viewer.closeInventory();
                }
            }
        }, 1L, 1L);
    }

    public void shutdown() {
        if (syncTask != null) {
            syncTask.cancel();
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof InvseeHolder holder)) {
            return;
        }
        // View only: block everything, including shift-clicking items in from your own inventory.
        if (!holder.canEdit()) {
            event.setCancelled(true);
            return;
        }
        if (event.getClickedInventory() == event.getView().getTopInventory() && InvseeHolder.isFiller(event.getSlot())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof InvseeHolder holder)) {
            return;
        }
        if (!holder.canEdit()) {
            event.setCancelled(true);
            return;
        }
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < InvseeHolder.SIZE && InvseeHolder.isFiller(rawSlot)) {
                event.setCancelled(true);
                return;
            }
        }
    }
}
