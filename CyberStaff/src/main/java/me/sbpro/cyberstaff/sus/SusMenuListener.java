package me.sbpro.cyberstaff.sus;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/** Routes clicks in the SUS inventory menus to {@link SusMenus}. */
public final class SusMenuListener implements Listener {

    private final SusManager manager;
    private final SusMenus menus;

    public SusMenuListener(
            SusManager manager,
            SusMenus menus
    ) {
        this.manager = manager;
        this.menus = menus;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        Inventory top = event.getView().getTopInventory();
        InventoryHolder holder = top.getHolder();

        if (!isSusMenu(holder)) {
            return;
        }

        event.setCancelled(true);

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= top.getSize()) {
            return;
        }

        // ---------------------------------------------- SUS player list
        if (holder instanceof SusMenuHolder list) {

            // Player heads -> player dialog
            if (slot < 45) {
                SusPlayer susPlayer = list.playerAt(slot);
                if (susPlayer != null) {
                    menus.openPlayerDialog(player, susPlayer);
                }
                return;
            }

            // Add SUS note -> pick a player
            if (slot == SusMenu.SLOT_ADD && player.hasPermission("cyber.staff.sus.add")) {
                menus.openPlayerPicker(player, 0);
                return;
            }

            // Previous page
            if (slot == 45 && list.page() > 0) {
                SusMenu.open(player, manager, list.page() - 1);
                return;
            }

            // Next page
            if (slot == 53) {
                int maxPage = Math.max(0, (int) Math.ceil(list.players().size() / 45.0) - 1);
                if (list.page() < maxPage) {
                    SusMenu.open(player, manager, list.page() + 1);
                }
            }
            return;
        }

        // ---------------------------------------------- Add note: pick a player
        if (holder instanceof SusPlayerPickerHolder picker) {

            if (slot == SusPlayerPickerHolder.SLOT_BACK) {
                SusMenu.open(player, manager, 0);
                return;
            }
            if (slot == SusPlayerPickerHolder.SLOT_PREVIOUS && picker.page() > 0) {
                menus.openPlayerPicker(player, picker.page() - 1);
                return;
            }
            if (slot == SusPlayerPickerHolder.SLOT_NEXT && picker.page() < picker.lastPage()) {
                menus.openPlayerPicker(player, picker.page() + 1);
                return;
            }

            SusPlayer target = picker.playerAt(slot);
            if (target != null) {
                menus.openAddReasonMenu(player, target);
            }
            return;
        }

        // ---------------------------------------------- Add reason menu
        if (holder instanceof SusReasonMenuHolder reasons) {

            if (slot == SusReasonMenuHolder.SLOT_BACK) {
                menus.openPlayerDialog(player, reasons.player());
                return;
            }

            if (slot == SusReasonMenuHolder.SLOT_OTHER) {
                player.closeInventory();
                menus.openCustomReason(player, reasons.player());
                return;
            }

            String reason = reasons.reasonAt(slot);
            if (reason != null) {
                menus.pickReason(player, reasons.player(), reason);
            }
            return;
        }

        // ---------------------------------------------- Confidence hopper
        if (holder instanceof SusConfidenceHolder confidence) {
            if (slot <= 4) {
                menus.applyConfidence(player, confidence, slot + 1);
            }
            return;
        }

        // ---------------------------------------------- Note menu (remove / confidence)
        if (holder instanceof SusNoteMenuHolder notes) {

            if (slot == SusNoteMenuHolder.SLOT_BACK) {
                menus.openPlayerDialog(player, notes.player());
                return;
            }

            SusNote note = notes.noteAt(slot);
            if (note == null) {
                return;
            }

            if (notes.mode() == SusNoteMenuHolder.Mode.CONFIDENCE) {
                menus.openConfidenceMenu(player, notes.player(), note.reason(), note);
            } else {
                menus.openRemoveConfirm(player, notes.player(), note);
            }
            return;
        }

        // ---------------------------------------------- Remove confirm
        if (holder instanceof SusConfirmHolder confirm) {

            if (slot == 16) {
                menus.removeConfirmed(player, confirm);
            } else if (slot == 10) {
                menus.openNoteMenu(player, confirm.player(), SusNoteMenuHolder.Mode.REMOVE);
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (isSusMenu(event.getView().getTopInventory().getHolder())) {
            event.setCancelled(true);
        }
    }

    private static boolean isSusMenu(InventoryHolder holder) {
        return holder instanceof SusMenuHolder
                || holder instanceof SusPlayerPickerHolder
                || holder instanceof SusReasonMenuHolder
                || holder instanceof SusConfidenceHolder
                || holder instanceof SusNoteMenuHolder
                || holder instanceof SusConfirmHolder;
    }
}
