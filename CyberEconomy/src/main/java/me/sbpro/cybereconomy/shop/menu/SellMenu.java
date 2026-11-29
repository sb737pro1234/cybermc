package me.sbpro.cybereconomy.shop.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.shop.ShopManager;
import me.sbpro.cybereconomy.shop.ShopTransactions;
import me.sbpro.cybereconomy.shop.config.NavBar;

/**
 * /sell: players drop items in and everything sellable is sold when the menu closes (the rest is given back).
 * The navigation bar shows the live total (%sell_total%, %sell_amount%) and a SELL button sells without closing.
 */
public final class SellMenu implements ShopMenu {

    private final ShopManager shop;
    private final Player player;
    private final Inventory inventory;
    private final int itemSlots;
    private Map<Integer, String> navActions = new HashMap<>();
    private boolean refreshQueued;
    private boolean closed;

    public SellMenu(ShopManager shop, Player player) {
        this.shop = shop;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, shop.settings().sellRows * 9, Messages.SELL_MENU_TITLE);
        this.itemSlots = inventory.getSize() - (shop.settings().sellNav.enabled() ? 9 : 0);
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
        renderNav();
        player.openInventory(inventory);
    }

    private void renderNav() {
        NavBar nav = shop.settings().sellNav;
        ShopTransactions.SellPreview preview = shop.transactions().preview(player, contents());

        Map<String, String> placeholders = shop.placeholders(player, shop.defaultEconomy(), 0, 1);
        placeholders.put("%sell_total%", shop.transactions().formatTotals(preview.totals()));
        placeholders.put("%sell_amount%", String.valueOf(preview.amount()));

        navActions = nav.render(inventory, player, 0, 1, placeholders, null, shop.logger());
    }

    /** Updates the total next tick (after the click or drag has moved the items). */
    public void queueRefresh() {
        if (refreshQueued || closed) return;
        refreshQueued = true;
        Bukkit.getScheduler().runTask(shop.plugin(), () -> {
            refreshQueued = false;
            if (!closed) renderNav();
        });
    }

    /** Whether a slot of the whole view is part of the navigation bar. */
    public boolean isNavSlot(int rawSlot) {
        return rawSlot >= itemSlots && rawSlot < inventory.getSize();
    }

    @Override
    public void click(InventoryClickEvent event) {
        // The navigation bar can't be changed
        if (isNavSlot(event.getRawSlot())) {
            event.setCancelled(true);
            String action = navActions.get(event.getSlot());
            if ("SELL".equals(action)) {
                sellNow();
            } else if ("CLOSE".equals(action) || "BACK".equals(action)) {
                player.closeInventory();
            }
            return;
        }

        // Shift-clicking or double-clicking items like the bar's panes would stack them onto the bar
        InventoryAction action = event.getAction();
        if (action == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }
        if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY && event.getClickedInventory() != inventory
                && isLikeNavItem(event.getCurrentItem())) {
            event.setCancelled(true);
            return;
        }

        queueRefresh();
    }

    /** Sells what's in the menu without closing it, unsellable items stay where they are. */
    private void sellNow() {
        List<ItemStack> items = new ArrayList<>();
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < itemSlots; slot++) {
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

        // Unsold items go back into the first slots they came from
        List<ItemStack> unsold = shop.transactions().sellMenu(player, items, false);
        for (int i = 0; i < unsold.size(); i++) {
            inventory.setItem(slots.get(i), unsold.get(i));
        }
        renderNav();
    }

    private List<ItemStack> contents() {
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < itemSlots; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack != null && !stack.isEmpty()) items.add(stack);
        }
        return items;
    }

    private boolean isLikeNavItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        for (int slot = itemSlots; slot < inventory.getSize(); slot++) {
            ItemStack nav = inventory.getItem(slot);
            if (nav != null && nav.isSimilar(stack)) return true;
        }
        return false;
    }

    @Override
    public void closed() {
        if (closed) return;
        closed = true;

        List<ItemStack> items = contents();
        for (int slot = 0; slot < itemSlots; slot++) inventory.setItem(slot, null);
        shop.transactions().sellMenu(player, items, true);
    }
}
