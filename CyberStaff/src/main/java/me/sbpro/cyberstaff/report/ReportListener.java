package me.sbpro.cyberstaff.report;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.sus.SusPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

import java.util.List;
import java.util.UUID;

public final class ReportListener implements Listener {

    private final CyberStaff plugin;
    private final ReportMenus menus;

    public ReportListener(CyberStaff plugin, ReportMenus menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {

        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof ReportMenuHolder holder)
                || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        event.setCancelled(true);

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= top.getSize()) {
            return;
        }

        switch (holder.type()) {

            // /report hopper: quick reasons + All Reasons
            case QUICK -> {
                if (slot == ReportMenuHolder.SLOT_ALL_REASONS) {
                    menus.openReasons(player, holder.targetUuid(), holder.targetName());
                    return;
                }
                String reason = holder.reasonAt(slot);
                if (reason != null) {
                    menus.submit(player, holder.targetUuid(), holder.targetName(), reason);
                }
            }

            // Full reason list + Other
            case REASONS -> {
                if (slot == ReportMenuHolder.SLOT_BACK) {
                    menus.openQuick(player, holder.targetUuid(), holder.targetName());
                    return;
                }
                if (slot == ReportMenuHolder.SLOT_OTHER) {
                    player.closeInventory();
                    menus.openCustom(player, holder.targetUuid(), holder.targetName());
                    return;
                }
                String reason = holder.reasonAt(slot);
                if (reason != null) {
                    menus.submit(player, holder.targetUuid(), holder.targetName(), reason);
                }
            }

            // Staff /reports list
            case LIST -> {
                if (slot == ReportMenuHolder.SLOT_PREVIOUS && holder.page() > 0) {
                    menus.openList(player, holder.page() - 1);
                    return;
                }
                if (slot == ReportMenuHolder.SLOT_NEXT && holder.page() < holder.lastPage()) {
                    menus.openList(player, holder.page() + 1);
                    return;
                }
                UUID target = holder.playerAt(slot);
                if (target != null) {
                    plugin.getSusMenus().openPlayerDialog(player,
                            new SusPlayer(target, menus.nameOf(target), List.of()));
                }
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof ReportMenuHolder) {
            event.setCancelled(true);
        }
    }
}
