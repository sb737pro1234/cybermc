package me.sbpro.cyberhub.launchpad;

import java.util.List;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import me.sbpro.cyberhub.Messages;

/** Builder wand bound to one launchpad: left-click adds a block, right-click removes it. */
public final class LaunchpadWand {

    private LaunchpadWand() {}

    private static NamespacedKey key(Plugin plugin) {
        return new NamespacedKey(plugin, "launchpad_wand");
    }

    public static ItemStack create(Plugin plugin, Launchpad pad) {
        ItemStack item = new ItemStack(Material.BREEZE_ROD);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text("Launchpad Wand", Messages.CYBER_BLUE, TextDecoration.BOLD)
                .append(Component.text(" (" + pad.name() + ")", NamedTextColor.GRAY)
                        .decoration(TextDecoration.BOLD, false))
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                line("Left-click a block to add it to the pad.", NamedTextColor.GRAY),
                line("Right-click a block to remove it.", NamedTextColor.GRAY),
                line("Pad blocks glow while you hold this.", NamedTextColor.DARK_GRAY)
        ));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(key(plugin), PersistentDataType.STRING, pad.name());

        item.setItemMeta(meta);
        return item;
    }

    /** The pad name this wand edits, or null if it isn't a wand. */
    public static String padName(Plugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(key(plugin), PersistentDataType.STRING);
    }

    private static Component line(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }
}
