package me.sbpro.cyberserverutils.lostitems;

import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;

/** Left click: take the item. Right click: give it straight back to whoever dropped it. */
public final class LostItemsListener implements Listener {

    private final CyberServerUtils plugin;

    public LostItemsListener(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof LostItemsMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player) || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot == LostItemsMenuHolder.PREVIOUS_SLOT || slot == LostItemsMenuHolder.NEXT_SLOT) {
            int page = holder.page() + (slot == LostItemsMenuHolder.NEXT_SLOT ? 1 : -1);
            LostItemsCommand.open(player, page, holder.filter(), holder.filterName());
            return;
        }

        LostItem lost = holder.itemAt(slot);
        if (lost == null) {
            return;
        }

        Player receiver = player;
        if (event.isRightClick()) {
            receiver = lost.droppedBy() == null ? null : Bukkit.getPlayer(lost.droppedBy());
            if (receiver == null) {
                player.sendMessage(Messages.LOST_ITEM_OWNER_OFFLINE);
                return;
            }
        }

        if (!hasRoom(receiver, lost.item())) {
            player.sendMessage(receiver == player ? Messages.LOST_ITEM_INVENTORY_FULL : Messages.lostItemOwnerFull(receiver.getName()));
            return;
        }

        if (!plugin.lostItems().remove(lost)) {
            player.sendMessage(Messages.LOST_ITEM_GONE);
        } else {
            receiver.getInventory().addItem(lost.item().clone());
            if (receiver == player) {
                player.sendMessage(Messages.lostItemTaken(lost.item()));
            } else {
                player.sendMessage(Messages.lostItemRefunded(lost.item(), receiver.getName()));
                receiver.sendMessage(Messages.lostItemReturned(lost.item()));
            }
        }
        LostItemsCommand.open(player, holder.page(), holder.filter(), holder.filterName());
    }

    /** Whether the whole stack fits, checked on a copy so nothing is lost. */
    private static boolean hasRoom(Player player, ItemStack item) {
        org.bukkit.inventory.Inventory copy = Bukkit.createInventory(null, 36);
        copy.setContents(player.getInventory().getStorageContents());
        Map<Integer, ItemStack> leftover = copy.addItem(item.clone());
        return leftover.isEmpty();
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof LostItemsMenuHolder) {
            event.setCancelled(true);
        }
    }
}
