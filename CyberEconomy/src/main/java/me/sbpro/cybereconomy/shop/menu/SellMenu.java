package me.sbpro.cybereconomy.shop.menu;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.shop.ShopManager;
import me.sbpro.cybereconomy.shop.ShopTransactions;

/**
 * /sell: players drop items in and everything sellable is sold when the menu closes (the rest is given back).
 * Shulker boxes with items inside have their sellable contents sold and are kept; empty ones are sold.
 * The last slot is the sell button: it shows the live total and sells straight away without closing.
 */
public final class SellMenu implements ShopMenu {

    private final ShopManager shop;
    private final Player player;
    private final Inventory inventory;
    private final int buttonSlot;
    private boolean refreshQueued;
    private boolean closed;

    public SellMenu(ShopManager shop, Player player) {
        this.shop = shop;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, shop.settings().sellRows * 9, Messages.SELL_MENU_TITLE);
        this.buttonSlot = inventory.getSize() - 1;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    @Override
    public Player viewer() {
        return player;
    }

    @Override
    public boolean allowsItems() {
        return true;
    }

    @Override
    public void open() {
        renderButton();
        player.openInventory(inventory);
    }

    private void renderButton() {
        ShopTransactions.SellPreview preview = shop.transactions().preview(player, contents());
        inventory.setItem(buttonSlot, Messages.sellButton(shop.transactions().formatTotals(preview.totals())));
    }

    /** Updates the button's total next tick (after the click or drag has moved the items). */
    public void queueRefresh() {
        if (refreshQueued || closed) return;
        refreshQueued = true;
        Bukkit.getScheduler().runTask(shop.plugin(), () -> {
            refreshQueued = false;
            if (!closed) renderButton();
        });
    }

    /** Whether a slot of the whole view is the sell button. */
    public boolean isButtonSlot(int rawSlot) {
        return rawSlot == buttonSlot;
    }

    @Override
    public void click(InventoryClickEvent event) {
        if (isButtonSlot(event.getRawSlot())) {
            event.setCancelled(true);
            sellNow();
            return;
        }

        // Double-clicking or shift-clicking lime panes would stack them onto the button
        InventoryAction action = event.getAction();
        if (action == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }
        if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY && event.getClickedInventory() != inventory
                && event.getCurrentItem() != null && event.getCurrentItem().isSimilar(inventory.getItem(buttonSlot))) {
            event.setCancelled(true);
            return;
        }

        queueRefresh();
    }

    /** Sells what's in the menu without closing it, unsellable items stay where they are. */
    private void sellNow() {
        List<ItemStack> items = new ArrayList<>();
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < buttonSlot; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.isEmpty()) continue;
            items.add(stack);
            slots.add(slot);
            inventory.setItem(slot, null);
        }
        if (items.isEmpty()) {
            player.playSound(Messages.SOUND_SHOP_ERROR);
            return;
        }

        // Unsold items (and shulker boxes that still hold items) go back into the slot they came from
        List<ItemStack> left = shop.transactions().sellMenu(player, items, false);
        for (int i = 0; i < left.size(); i++) {
            inventory.setItem(slots.get(i), left.get(i));
        }
        renderButton();
    }

    private List<ItemStack> contents() {
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < buttonSlot; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack != null && !stack.isEmpty()) items.add(stack);
        }
        return items;
    }

    @Override
    public void closed() {
        if (closed) return;
        closed = true;

        List<ItemStack> items = contents();
        for (int slot = 0; slot < buttonSlot; slot++) inventory.setItem(slot, null);
        shop.transactions().sellMenu(player, items, true);
    }
}
