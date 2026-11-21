package me.sbpro.cybereconomyplus.util;

import java.util.Base64;

import org.bukkit.inventory.ItemStack;

/** Stores items in YAML as Base64 of Paper's versioned item bytes (survives Minecraft updates). */
public final class ItemSerializer {

    private ItemSerializer() {}

    public static String serialize(ItemStack item) {
        return Base64.getEncoder().encodeToString(item.serializeAsBytes());
    }

    /** Returns null if the data is missing or can't be read. */
    public static ItemStack deserialize(String data) {
        if (data == null || data.isEmpty()) return null;
        try {
            return ItemStack.deserializeBytes(Base64.getDecoder().decode(data));
        } catch (RuntimeException exception) {
            return null;
        }
    }
}
