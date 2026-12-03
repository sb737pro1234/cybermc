package me.sbpro.cyberstaff.rollback;

import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;

/**
 * Turns item arrays into the text stored in backup files, and back.
 *
 * New backups use Paper's item format ("CYBER:1:" + base64), which keeps every item component and is
 * upgraded by the server between Minecraft versions. Old InventoryRollbackPlus backups (its formats 1-3)
 * can still be read, so its backups folder can be copied over.
 *
 * Call these on the main thread (items need the server's registries).
 */
final class ItemData {

    private static final String PREFIX = "CYBER:1:";
    private static final String IRP_PREFIX = "IRP_VERSION:";

    private ItemData() {
    }

    static String encode(ItemStack[] items) {
        ItemStack[] copy = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            copy[i] = items[i] == null ? ItemStack.empty() : items[i];
        }
        return PREFIX + Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(copy));
    }

    /** @return the items, or an empty array when there's no data */
    static ItemStack[] decode(String data) throws IOException {
        if (data == null || data.isEmpty()) {
            return new ItemStack[0];
        }
        if (data.startsWith(PREFIX)) {
            return ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(data.substring(PREFIX.length())));
        }
        return decodeInventoryRollbackPlus(data);
    }

    // ================================================================
    //                  InventoryRollbackPlus backups
    // ================================================================

    private static ItemStack[] decodeInventoryRollbackPlus(String data) throws IOException {
        String unwrapped;
        try {
            unwrapped = new String(Base64.getMimeDecoder().decode(data), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException exception) {
            unwrapped = "";
        }

        // Formats 2 and 3: base64("IRP_VERSION:<n>:" + payload)
        if (unwrapped.startsWith(IRP_PREFIX)) {
            String rest = unwrapped.substring(IRP_PREFIX.length());
            int colon = rest.indexOf(':');
            if (colon < 0) {
                throw new IOException("Malformed InventoryRollbackPlus data");
            }
            String version = rest.substring(0, colon);
            byte[] payload = Base64.getDecoder().decode(rest.substring(colon + 1));
            return switch (version) {
                case "2" -> readVersion2(new ByteArrayInputStream(payload));
                case "3" -> {
                    try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(payload))) {
                        yield readVersion2(in);
                    }
                }
                default -> throw new IOException("Unsupported InventoryRollbackPlus data version " + version);
            };
        }

        // Format 1: base64 of a Bukkit object stream (item count, then each item)
        return readVersion1(Base64.getMimeDecoder().decode(data));
    }

    /** Count, then for each item its length (0 = empty) and its Bukkit-serialized bytes. Ints are little-endian. */
    private static ItemStack[] readVersion2(InputStream in) throws IOException {
        ItemStack[] items = new ItemStack[readInt(in)];
        for (int i = 0; i < items.length; i++) {
            int length = readInt(in);
            if (length == 0) {
                continue;
            }
            byte[] bytes = in.readNBytes(length);
            items[i] = readObject(bytes);
        }
        return items;
    }

    @SuppressWarnings("deprecation")
    private static ItemStack[] readVersion1(byte[] bytes) throws IOException {
        try (BukkitObjectInputStream in = new BukkitObjectInputStream(new ByteArrayInputStream(bytes))) {
            ItemStack[] items = new ItemStack[in.readInt()];
            for (int i = 0; i < items.length; i++) {
                items[i] = (ItemStack) in.readObject();
            }
            return items;
        } catch (ClassNotFoundException exception) {
            throw new IOException(exception);
        }
    }

    @SuppressWarnings("deprecation")
    private static ItemStack readObject(byte[] bytes) throws IOException {
        try (BukkitObjectInputStream in = new BukkitObjectInputStream(new ByteArrayInputStream(bytes))) {
            return (ItemStack) in.readObject();
        } catch (ClassNotFoundException exception) {
            throw new IOException(exception);
        }
    }

    private static int readInt(InputStream in) throws IOException {
        int value = 0;
        for (int i = 0; i < 4; i++) {
            int read = in.read();
            if (read < 0) {
                throw new IOException("Unexpected end of InventoryRollbackPlus data");
            }
            value |= (read & 0xFF) << (i * 8);
        }
        return value;
    }
}
