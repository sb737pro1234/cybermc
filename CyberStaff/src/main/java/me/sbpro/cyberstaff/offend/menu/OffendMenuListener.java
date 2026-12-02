package me.sbpro.cyberstaff.offend.menu;

import me.sbpro.cyberstaff.reason.PunishmentReason;
import me.sbpro.cyberstaff.reason.ReasonManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import java.util.UUID;

/** Clicks in the /offend menus. */
public final class OffendMenuListener implements Listener {

    private final OffendMenus menus;

    public OffendMenuListener(OffendMenus menus) {
        this.menus = menus;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof OffendMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)
                || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int slot = event.getSlot();

        switch (holder.type()) {

            case PLAYERS -> {
                if (slot == OffendMenuHolder.SLOT_PREVIOUS && holder.page() > 0) {
                    menus.openPlayers(player, holder.page() - 1);
                } else if (slot == OffendMenuHolder.SLOT_NEXT && holder.page() < holder.lastPage()) {
                    menus.openPlayers(player, holder.page() + 1);
                } else if (slot == OffendMenuHolder.SLOT_ANVIL) {
                    player.closeInventory();
                    menus.openOfflinePlayer(player);
                } else {
                    String entry = holder.entryAt(slot);
                    Player target = entry == null ? null : Bukkit.getPlayer(UUID.fromString(entry));
                    if (target != null) {
                        menus.openReasons(player, target.getUniqueId(), target.getName(), 0);
                    }
                }
            }

            case REASONS -> {
                if (slot == OffendMenuHolder.SLOT_PREVIOUS && holder.page() > 0) {
                    menus.openReasons(player, holder.targetUuid(), holder.targetName(), holder.page() - 1, holder.back());
                } else if (slot == OffendMenuHolder.SLOT_NEXT && holder.page() < holder.lastPage()) {
                    menus.openReasons(player, holder.targetUuid(), holder.targetName(), holder.page() + 1, holder.back());
                } else if (slot == OffendMenuHolder.SLOT_BACK) {
                    holder.onEsc(player);
                } else if (slot == OffendMenuHolder.SLOT_ANVIL) {
                    player.closeInventory();
                    menus.openCustomReason(player, holder.targetUuid(), holder.targetName(), holder.back());
                } else {
                    String id = holder.entryAt(slot);
                    PunishmentReason reason = id == null ? null : menus.reason(id);
                    if (reason != null) {
                        menus.openConfirm(player, holder.targetUuid(), holder.targetName(), reason, holder.back());
                    }
                }
            }

            case TIERS -> {
                if (slot == OffendMenuHolder.SLOT_BACK) {
                    holder.onEsc(player);
                    return;
                }
                String tier = holder.entryAt(slot);
                if (tier != null) {
                    PunishmentReason custom = new PunishmentReason(ReasonManager.CUSTOM_ID, holder.customReason(), tier);
                    menus.openConfirm(player, holder.targetUuid(), holder.targetName(), custom, holder.back());
                }
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof OffendMenuHolder) {
            event.setCancelled(true);
        }
    }
}
