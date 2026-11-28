package me.sbpro.cyberprofiles.friends;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

import java.util.UUID;

public final class FriendsMenuListener implements Listener {

    private final FriendsMenus menus;

    public FriendsMenuListener(FriendsMenus menus) {
        this.menus = menus;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {

        Inventory top = event.getView().getTopInventory();

        if (!(top.getHolder() instanceof FriendsListHolder holder)) {
            return;
        }

        // Nothing may be taken, moved or shift-clicked in or out of the menu.
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player) || event.getClickedInventory() != top) {
            return;
        }

        int slot = event.getSlot();

        boolean view = holder.mode() == FriendsListHolder.Mode.VIEW && holder.owner() != null;

        if (slot == FriendsListHolder.SLOT_BACK) {
            click(player);
            if (view) {
                // Back to the profile of whoever's friends these are.
                menus.profileMenu().open(player, Bukkit.getOfflinePlayer(holder.owner()));
            } else {
                menus.openMainDialog(player);
            }
            return;
        }
        if (slot == FriendsListHolder.SLOT_PREVIOUS && holder.page() > 0) {
            click(player);
            openPage(player, holder, holder.page() - 1);
            return;
        }
        if (slot == FriendsListHolder.SLOT_NEXT && holder.page() < holder.lastPage()) {
            click(player);
            openPage(player, holder, holder.page() + 1);
            return;
        }

        UUID target = holder.playerAt(slot);
        if (target == null) {
            return;
        }

        click(player);

        switch (holder.mode()) {
            case FRIENDS -> menus.openFriendDialog(player, Bukkit.getOfflinePlayer(target));
            case REQUESTS -> menus.openRequestDialog(player, Bukkit.getOfflinePlayer(target));
            case ADD -> menus.addFromPicker(player, target, holder.page());
            case VIEW -> menus.profileMenu().open(player, Bukkit.getOfflinePlayer(target));
        }
    }

    private void openPage(Player player, FriendsListHolder holder, int page) {
        if (holder.mode() == FriendsListHolder.Mode.VIEW && holder.owner() != null) {
            menus.openView(player, Bukkit.getOfflinePlayer(holder.owner()), page);
        } else {
            menus.openList(player, holder.mode(), page);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof FriendsListHolder) {
            event.setCancelled(true);
        }
    }

    private static void click(Player player) {
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.0f);
    }
}
