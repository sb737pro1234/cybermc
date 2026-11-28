package me.sbpro.cyberserverutils.lostitems;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import me.sbpro.cyberserverutils.Messages;

/**
 * 54-slot /lostitems menu: 45 items per page (newest first), bottom row previous (45), info (49), next (53).
 * filter is the player whose drops are shown, or null for everything.
 */
public final class LostItemsMenuHolder implements InventoryHolder {

    public static final int PAGE_SIZE = 45;
    public static final int PREVIOUS_SLOT = 45;
    public static final int INFO_SLOT = 49;
    public static final int NEXT_SLOT = 53;

    private final Inventory inventory;
    private final List<LostItem> items;
    private final int page;
    private final UUID filter;
    private final String filterName;

    public LostItemsMenuHolder(List<LostItem> items, int page, UUID filter, String filterName, long keepMinutes) {
        this.items = items;
        this.page = Math.clamp(page, 0, Math.max(0, pages() - 1));
        this.filter = filter;
        this.filterName = filterName;
        this.inventory = Bukkit.createInventory(this, 54, Messages.lostItemsTitle(filterName));

        for (int slot = 0; slot < PAGE_SIZE; slot++) {
            LostItem item = itemAt(slot);
            if (item != null) {
                inventory.setItem(slot, display(item));
            }
        }

        if (this.page > 0) {
            inventory.setItem(PREVIOUS_SLOT, button(Material.ARROW, Messages.LOST_ITEMS_PREVIOUS, List.of()));
        }
        if (this.page < pages() - 1) {
            inventory.setItem(NEXT_SLOT, button(Material.ARROW, Messages.LOST_ITEMS_NEXT, List.of()));
        }
        inventory.setItem(INFO_SLOT, button(Material.BOOK, Messages.LOST_ITEMS_INFO_NAME,
                Messages.lostItemsInfoLore(items.size(), this.page + 1, Math.max(1, pages()), keepMinutes)));
    }

    /** The lost item with its normal lore plus who dropped it, where and when. */
    private static ItemStack display(LostItem lost) {
        ItemStack item = lost.item().clone();
        ItemMeta meta = item.getItemMeta();
        List<Component> lore = new ArrayList<>();
        if (meta.hasLore() && meta.lore() != null) {
            lore.addAll(meta.lore());
            lore.add(Component.empty());
        }
        lore.addAll(Messages.lostItemLore(lost));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack button(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private int pages() {
        return (items.size() + PAGE_SIZE - 1) / PAGE_SIZE;
    }

    public LostItem itemAt(int slot) {
        if (slot < 0 || slot >= PAGE_SIZE) {
            return null;
        }
        int index = page * PAGE_SIZE + slot;
        return index < items.size() ? items.get(index) : null;
    }

    public int page() {
        return page;
    }

    public UUID filter() {
        return filter;
    }

    public String filterName() {
        return filterName;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
