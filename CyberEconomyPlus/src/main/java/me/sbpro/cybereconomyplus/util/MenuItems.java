package me.sbpro.cybereconomyplus.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

/** Shared menu item builders and inventory helpers. */
public final class MenuItems {

    private MenuItems() {}

    public static ItemStack item(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.displayName(noItalic(name));
            if (!lore.isEmpty()) meta.lore(lore.stream().map(MenuItems::noItalic).toList());
        });
        return item;
    }

    public static ItemStack head(OfflinePlayer owner, Component name, List<Component> lore) {
        ItemStack item = item(Material.PLAYER_HEAD, name, lore);
        item.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(owner));
        return item;
    }

    public static ItemStack filler() {
        return pane(Material.GRAY_STAINED_GLASS_PANE);
    }

    /** Blue pane matching the plugin colour, used as a divider. */
    public static ItemStack divider() {
        return pane(Material.BLUE_STAINED_GLASS_PANE);
    }

    private static ItemStack pane(Material material) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> meta.setHideTooltip(true));
        return item;
    }

    /** A copy of the item with extra lore lines added under its own lore. */
    public static ItemStack withExtraLore(ItemStack original, List<Component> extra) {
        ItemStack item = original.clone();
        item.editMeta(meta -> {
            List<Component> existing = meta.lore();
            List<Component> lore = existing == null ? new ArrayList<>() : new ArrayList<>(existing);
            if (!lore.isEmpty()) lore.add(Component.empty());
            extra.forEach(line -> lore.add(noItalic(line)));
            meta.lore(lore);
        });
        return item;
    }

    public static Component noItalic(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** Gives the items to the player, dropping anything that doesn't fit at their feet. */
    public static void giveOrDrop(Player player, ItemStack... items) {
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(items);
        Location location = player.getLocation();
        leftovers.values().forEach(left -> player.getWorld().dropItemNaturally(location, left));
    }
}
