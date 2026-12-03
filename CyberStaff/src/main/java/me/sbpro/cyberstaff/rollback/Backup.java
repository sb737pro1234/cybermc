package me.sbpro.cyberstaff.rollback;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.io.IOException;
import java.util.UUID;

/**
 * One saved backup: the items (still encoded, see {@link ItemData}) plus health, hunger, XP and where it was taken.
 *
 * @param xp level + progress to the next level, e.g. 30.5 (the same as InventoryRollbackPlus)
 * @param deathReason the death message for death backups, otherwise null
 */
public record Backup(
        UUID uuid,
        LogType type,
        long timestamp,
        String inventory,
        String armour,
        String enderChest,
        double xp,
        double health,
        int hunger,
        float saturation,
        String world,
        double x,
        double y,
        double z,
        String deathReason
) {

    /** The decoded items. {@code storage} is 36 slots (hotbar first), {@code armour} is boots to helmet. */
    public record Items(ItemStack[] storage, ItemStack[] armour, ItemStack offHand, ItemStack[] enderChest) {

        public boolean isEmpty() {
            return empty(storage) && empty(armour) && (offHand == null || offHand.isEmpty());
        }

        private static boolean empty(ItemStack[] items) {
            for (ItemStack item : items) {
                if (item != null && !item.isEmpty()) {
                    return false;
                }
            }
            return true;
        }
    }

    /** Takes a backup of the player right now. Main thread only. */
    public static Backup of(Player player, LogType type, String deathReason) {
        PlayerInventory inventory = player.getInventory();
        Location location = player.getLocation();
        return new Backup(
                player.getUniqueId(),
                type,
                System.currentTimeMillis(),
                ItemData.encode(inventory.getContents()),
                ItemData.encode(inventory.getArmorContents()),
                ItemData.encode(player.getEnderChest().getContents()),
                player.getLevel() + player.getExp(),
                player.getHealth(),
                player.getFoodLevel(),
                player.getSaturation(),
                location.getWorld().getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                deathReason
        );
    }

    /** Decodes the items. Main thread only. */
    public Items items() throws IOException {
        ItemStack[] contents = ItemData.decode(inventory);
        ItemStack[] savedArmour = ItemData.decode(armour);

        // "inventory" is PlayerInventory#getContents(): 36 storage slots, then (on newer versions) armour and off hand.
        ItemStack[] storage = new ItemStack[36];
        System.arraycopy(contents, 0, storage, 0, Math.min(36, contents.length));

        ItemStack[] armourSlots = new ItemStack[4];
        if (savedArmour.length > 0) {
            System.arraycopy(savedArmour, 0, armourSlots, 0, Math.min(4, savedArmour.length));
        } else if (contents.length >= 40) {
            System.arraycopy(contents, 36, armourSlots, 0, 4);
        }

        ItemStack offHand = contents.length >= 41 ? contents[40] : null;
        return new Items(storage, armourSlots, offHand, ItemData.decode(enderChest));
    }

    /** Where it was taken, or null if that world isn't loaded. */
    public Location location() {
        World loaded = world == null ? null : Bukkit.getWorld(world);
        return loaded == null ? null : new Location(loaded, x, y, z);
    }

    public int level() {
        return (int) Math.floor(xp);
    }
}
