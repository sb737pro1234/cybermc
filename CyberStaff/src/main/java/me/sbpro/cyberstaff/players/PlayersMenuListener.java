package me.sbpro.cyberstaff.players;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.util.MenuReturn;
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
        int page = holder.page();

        if (slot == PlayersMenuHolder.SLOT_PREVIOUS && page > 0) {
            menus.openList(player, page - 1);
        } else if (slot == PlayersMenuHolder.SLOT_NEXT && page < holder.lastPage()) {
            menus.openList(player, page + 1);
        } else if (slot == PlayersMenuHolder.SLOT_SORT) {
            // Left click: next sort, right click: previous
            menus.cycleSort(player, event.isRightClick());
            menus.openList(player, 0);
        } else if (slot == PlayersMenuHolder.SLOT_ADD_SUS && player.hasPermission("cyber.staff.sus.add")) {
            plugin.getSusMenus().openPlayerPicker(player, 0);
        } else if (slot == PlayersMenuHolder.SLOT_TAKE_ACTION) {
            if (!player.hasPermission("cyber.staff")) {
                player.sendMessage(Messages.NO_PERMISSION);
            } else if (plugin.getStaffModeManager().require(player)) {
                MenuReturn.open(player,
                        () -> plugin.getOffendMenus().openPlayers(player, 0),
                        () -> menus.openList(player, page));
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
        if (event.getView().getTopInventory().getHolder(false) instanceof PlayersMenuHolder) {
            event.setCancelled(true);
        }
    }
}
