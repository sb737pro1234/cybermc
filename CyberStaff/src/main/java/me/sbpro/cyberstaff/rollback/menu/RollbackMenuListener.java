package me.sbpro.cyberstaff.rollback.menu;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.Set;

/**
 * Clicks in the rollback menus. Buttons do their thing; in a backup or its ender chest, staff with
 * cyber.staff.rollback.restore can take items out (never put any in).
 */
public final class RollbackMenuListener implements Listener {

    /** Ways of taking an item out of a backup slot. */
    private static final Set<InventoryAction> TAKE = Set.of(
            InventoryAction.PICKUP_ALL, InventoryAction.PICKUP_HALF, InventoryAction.PICKUP_ONE,
            InventoryAction.PICKUP_SOME, InventoryAction.MOVE_TO_OTHER_INVENTORY,
            InventoryAction.DROP_ALL_SLOT, InventoryAction.DROP_ONE_SLOT, InventoryAction.CLONE_STACK);

    private final RollbackMenus menus;

    public RollbackMenuListener(RollbackMenus menus) {
        this.menus = menus;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        InventoryHolder holder = top.getHolder(false);
        if (!isRollbackMenu(holder) || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        // Your own inventory: normal clicks are fine, but nothing goes into (or is collected from) the menu.
        if (event.getClickedInventory() != top) {
            if (event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY
                    || event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
                event.setCancelled(true);
            }
            return;
        }

        int slot = event.getSlot();
        boolean itemSlot = (holder instanceof RollbackBackupHolder && slot <= RollbackBackupHolder.LAST_ITEM_SLOT)
                || (holder instanceof RollbackEnderChestHolder && slot < RollbackEnderChestHolder.ITEM_SLOTS);
        if (itemSlot && TAKE.contains(event.getAction()) && player.hasPermission(RollbackMenus.PERMISSION_RESTORE)) {
            return;
        }
        event.setCancelled(true);
        if (itemSlot) {
            return;
        }

        switch (holder) {
            case RollbackPlayersHolder players -> clickPlayers(player, players, slot);
            case RollbackListHolder list -> clickList(player, list, slot);
            case RollbackBackupHolder backup -> clickBackup(player, backup, slot);
            case RollbackEnderChestHolder enderChest -> clickEnderChest(player, enderChest, slot);
            default -> {
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDrag(InventoryDragEvent event) {
        if (!isRollbackMenu(event.getView().getTopInventory().getHolder(false))) {
            return;
        }
        int topSize = event.getView().getTopInventory().getSize();
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < topSize) {
                event.setCancelled(true);
                return;
            }
        }
    }

    private static boolean isRollbackMenu(InventoryHolder holder) {
        return holder instanceof RollbackPlayersHolder || holder instanceof RollbackListHolder
                || holder instanceof RollbackBackupHolder || holder instanceof RollbackEnderChestHolder;
    }

    private void clickPlayers(Player player, RollbackPlayersHolder holder, int slot) {
        switch (slot) {
            case RollbackPlayersHolder.SLOT_PREVIOUS -> {
                if (holder.page() > 0) {
                    menus.openPlayers(player, holder.page() - 1, holder.back());
                }
            }
            case RollbackPlayersHolder.SLOT_NEXT -> {
                if (holder.page() < holder.lastPage()) {
                    menus.openPlayers(player, holder.page() + 1, holder.back());
                }
            }
            case RollbackPlayersHolder.SLOT_SEARCH -> menus.search(player, holder.page(), holder.back());
            default -> {
                RollbackPlayersHolder.Entry entry = holder.playerAt(slot);
                if (entry != null) {
                    int page = holder.page();
                    Runnable back = holder.back();
                    menus.openTypes(player, new RollbackTarget(entry.uuid(), entry.name(),
                            () -> menus.openPlayers(player, page, back)));
                }
            }
        }
    }

    private void clickList(Player player, RollbackListHolder holder, int slot) {
        switch (slot) {
            case RollbackListHolder.SLOT_PREVIOUS -> {
                if (holder.page() > 0) {
                    menus.openList(player, holder.target(), holder.type(), holder.page() - 1);
                }
            }
            case RollbackListHolder.SLOT_NEXT -> {
                if (holder.page() < holder.lastPage()) {
                    menus.openList(player, holder.target(), holder.type(), holder.page() + 1);
                }
            }
            case RollbackListHolder.SLOT_BACK -> menus.openTypes(player, holder.target());
            default -> {
                Long timestamp = holder.timestampAt(slot);
                if (timestamp != null) {
                    menus.openBackup(player, holder.target(), holder.type(), timestamp, holder.page());
                }
            }
        }
    }

    private void clickBackup(Player player, RollbackBackupHolder holder, int slot) {
        switch (slot) {
            case RollbackBackupHolder.SLOT_BACK ->
                    menus.openList(player, holder.target(), holder.backup().type(), holder.listPage());
            case RollbackBackupHolder.SLOT_SHULKERS -> menus.exportShulkers(player, holder);
            case RollbackBackupHolder.SLOT_OVERWRITE -> menus.confirmOverwrite(player, holder);
            case RollbackBackupHolder.SLOT_TELEPORT -> menus.teleport(player, holder);
            case RollbackBackupHolder.SLOT_ENDER_CHEST -> menus.showEnderChest(player, holder);
            case RollbackBackupHolder.SLOT_HEALTH -> menus.restoreHealth(player, holder);
            case RollbackBackupHolder.SLOT_XP -> menus.restoreXp(player, holder);
            default -> {
            }
        }
    }

    private void clickEnderChest(Player player, RollbackEnderChestHolder holder, int slot) {
        switch (slot) {
            case RollbackEnderChestHolder.SLOT_BACK -> {
                RollbackBackupHolder backup = holder.backup();
                menus.showBackup(player, backup.target(), backup.backup(), backup.items(), backup.listPage());
            }
            case RollbackEnderChestHolder.SLOT_RESTORE -> menus.confirmEnderChest(player, holder);
            default -> {
            }
        }
    }
}
