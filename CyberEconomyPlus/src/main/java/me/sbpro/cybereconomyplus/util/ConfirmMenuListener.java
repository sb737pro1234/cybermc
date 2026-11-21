package me.sbpro.cybereconomyplus.util;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Nothing in a confirm menu can be moved; the red and green panes cancel or confirm. */
public final class ConfirmMenuListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof ConfirmMenu menu)) return;

        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        if (event.getSlot() == ConfirmMenu.CONFIRM_SLOT) {
            menu.confirm();
        } else if (event.getSlot() == ConfirmMenu.CANCEL_SLOT) {
            menu.cancel();
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof ConfirmMenu) event.setCancelled(true);
    }
}
