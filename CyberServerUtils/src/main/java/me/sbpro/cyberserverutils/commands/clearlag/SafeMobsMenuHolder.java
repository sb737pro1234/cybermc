package me.sbpro.cyberserverutils.commands.clearlag;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cyberserverutils.Messages;

/**
 * /clearlag safemobs: every entity type in the entity-clearing whitelist (A-Z), shown with its spawn egg.
 * Things without an egg (armour stands, minecarts, item frames...) use their own item, otherwise a name tag.
 * View only, at most 54 entries.
 */
public final class SafeMobsMenuHolder implements InventoryHolder {

    private static final int MAX_SLOTS = 54;

    private final Inventory inventory;

    private SafeMobsMenuHolder(List<EntityType> types) {
        int rows = Math.clamp((types.size() + 8) / 9, 1, 6);
        this.inventory = Bukkit.createInventory(this, rows * 9, Messages.SAFE_MOBS_TITLE);

        for (int slot = 0; slot < types.size() && slot < MAX_SLOTS; slot++) {
            EntityType type = types.get(slot);
            ItemStack item = icon(type);
            item.editMeta(meta -> {
                meta.displayName(Messages.safeMobName(type));
                meta.lore(Messages.SAFE_MOB_LORE);
            });
            inventory.setItem(slot, item);
        }
    }

    /** The menu, or null when no whitelisted name is a real entity type. */
    public static SafeMobsMenuHolder create(Iterable<String> whitelist) {
        List<EntityType> types = new java.util.ArrayList<>();
        for (String name : whitelist) {
            EntityType type = entityType(name);
            if (type != null && type != EntityType.UNKNOWN) types.add(type);
        }
        if (types.isEmpty()) return null;

        types.sort(Comparator.comparing(type -> type.name()));
        return new SafeMobsMenuHolder(types);
    }

    private static EntityType entityType(String name) {
        try {
            return EntityType.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static ItemStack icon(EntityType type) {
        Material egg = Bukkit.getItemFactory().getSpawnEgg(type);
        if (egg != null) return new ItemStack(egg);

        Material material = Objects.requireNonNullElse(Material.matchMaterial(type.name()), Material.NAME_TAG);
        if (type == EntityType.LEASH_KNOT) material = Material.LEAD;
        if (type == EntityType.CUSHION) material = Material.WHITE_CUSHION;
        return new ItemStack(material.isItem() ? material : Material.NAME_TAG);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
