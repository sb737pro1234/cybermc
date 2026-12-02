package me.sbpro.cyberstaff.players;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Clicks in the /players list. */
public final class PlayersMenuListener implements Listener {

    private final CyberStaff plugin;
    private final PlayersMenus menus;

    public PlayersMenuListener(CyberStaff plugin, PlayersMenus menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    @EventHandler
    public void onSortClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof PlayersSortHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getWhoClicked() instanceof Player player
                && event.getClickedInventory() == event.getView().getTopInventory()) {
            PlayersSort sort = holder.sortAt(event.getSlot());
            if (sort != null) {
                menus.setSort(player, sort);
                menus.openList(player, 0);
            }
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof PlayersMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)
                || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int slot = event.getSlot();

        if (slot == PlayersMenuHolder.SLOT_PREVIOUS && holder.page() > 0) {
            menus.openList(player, holder.page() - 1);
        } else if (slot == PlayersMenuHolder.SLOT_NEXT && holder.page() < holder.lastPage()) {
            menus.openList(player, holder.page() + 1);
        } else if (slot == PlayersMenuHolder.SLOT_SORT) {
            menus.openSortMenu(player);
        } else if (slot == PlayersMenuHolder.SLOT_ADD_SUS && player.hasPermission("cyber.staff.sus.add")) {
            plugin.getSusMenus().openPlayerPicker(player, 0);
        } else if (slot == PlayersMenuHolder.SLOT_TAKE_ACTION) {
            if (!player.hasPermission("cyber.staff")) {
                player.sendMessage(Messages.NO_PERMISSION);
            } else if (plugin.getStaffModeManager().require(player)) {
                plugin.getOffendMenus().openPlayers(player, 0);
            }
        } else {
            PlayersMenuHolder.Entry entry = holder.playerAt(slot);
            if (entry != null) {
                menus.openPlayer(player, entry.uuid(), entry.name());
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof PlayersMenuHolder
                || event.getView().getTopInventory().getHolder(false) instanceof PlayersSortHolder) {
            event.setCancelled(true);
        }
    }
}
