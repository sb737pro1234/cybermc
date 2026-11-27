package me.sbpro.cyberstaff.commands.invsee;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Makes /invsee view only for staff without cyber.staff.invsee.modify. */
public final class InvseeListener implements Listener {

    /** Staff currently looking at someone's inventory without edit permission. */
    private final Set<UUID> viewOnly = new HashSet<>();

    public void track(Player viewer, boolean canEdit) {
        if (canEdit) {
            viewOnly.remove(viewer.getUniqueId());
        } else {
            viewOnly.add(viewer.getUniqueId());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (viewOnly.contains(event.getWhoClicked().getUniqueId())) {
            // Blocks taking items, and shift-clicking items into their inventory.
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (viewOnly.contains(event.getWhoClicked().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        viewOnly.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        viewOnly.remove(event.getPlayer().getUniqueId());
    }
}
