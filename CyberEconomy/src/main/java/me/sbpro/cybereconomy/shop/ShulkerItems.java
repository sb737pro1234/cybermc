package me.sbpro.cybereconomy.shop;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemContainerContents;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.ShulkerBox;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

/**
 * Shulker box items in the shop: a box with items inside is never sold itself (its contents are),
 * and an empty box of any colour sells as a plain shulker box.
 */
final class ShulkerItems {

    private ShulkerItems() {}

    static boolean isShulker(ItemStack stack) {
        return stack != null && Tag.SHULKER_BOXES.isTagged(stack.getType());
    }

    /** Whether this is a shulker box with at least one item inside. */
    static boolean hasContents(ItemStack stack) {
        if (!isShulker(stack)) return false;
        ItemContainerContents container = stack.getData(DataComponentTypes.CONTAINER);
        return container != null && container.contents().stream().anyMatch(item -> item != null && !item.isEmpty());
    }

    /** The box's 27 slots, in order (empty slots are null). */
    static ItemStack[] contents(ItemStack shulker) {
        if (!(shulker.getItemMeta() instanceof BlockStateMeta meta)
                || !(meta.getBlockState() instanceof ShulkerBox box)) return new ItemStack[0];
        return box.getInventory().getContents();
    }

    /** Writes the slots back into the box item. */
    static void setContents(ItemStack shulker, ItemStack[] contents) {
        if (!(shulker.getItemMeta() instanceof BlockStateMeta meta)
                || !(meta.getBlockState() instanceof ShulkerBox box)) return;
        box.getInventory().setContents(contents);
        meta.setBlockState(box);
        shulker.setItemMeta(meta);
    }

    /** An empty box of any colour as a plain shulker box (for finding its shop item). */
    static ItemStack asPlain(ItemStack shulker) {
        ItemStack plain = shulker.withType(Material.SHULKER_BOX);
        plain.resetData(DataComponentTypes.CONTAINER);
        return plain;
    }
}
