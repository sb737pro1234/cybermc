package me.sbpro.dimensionlock.menu;

import java.util.List;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import me.sbpro.dimensionlock.Messages;
import me.sbpro.dimensionlock.SBProDimensionLock;

/** Base for the dimension menus. {@link MenuListener} sends clicks in the top inventory to {@link #click}. */
public abstract class Menu implements InventoryHolder {

    protected final SBProDimensionLock plugin;
    protected final Inventory inventory;

    protected Menu(SBProDimensionLock plugin, int size, Component title) {
        this.plugin = plugin;
        this.inventory = Bukkit.createInventory(this, size, title);
    }

    /** Draws the items for this viewer. */
    public abstract void render(Player viewer);

    public abstract void click(Player player, int slot, ClickType click);

    /** True if the menu should be redrawn every second while open (timers). */
    public boolean liveRefresh() {
        return false;
    }

    public void open(Player player) {
        render(player);
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    protected void fill() {
        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, Messages.FILLER_NAME, List.of());
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
    }

    protected static ItemStack item(Material material, Component name, List<Component> lore) {
        return item(material, name, lore, false);
    }

    protected static ItemStack item(Material material, Component name, List<Component> lore, boolean glint) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        if (glint) meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
        return item;
    }

    /** Runs next tick (opening menus straight from a click event can misbehave). */
    protected void later(Runnable task) {
        Bukkit.getScheduler().runTask(plugin, task);
    }
}
