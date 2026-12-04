package me.sbpro.cybersurvival.commands.enderchest;

import me.sbpro.cybersurvival.CyberSurvival;
import me.sbpro.cybersurvival.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.Statistic;
import org.bukkit.block.Block;
import org.bukkit.block.EnderChest;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Ender chests with up to 6 rows, sized by permission.
 *
 * Rows 1-3 are stored in the player's vanilla ender chest, so nothing is lost if this
 * feature is ever removed. Rows 4-6 are stored in the player's PersistentDataContainer.
 * Items in rows a player no longer has permission for are kept, just hidden.
 */
public final class EnderChestManager {

    public static final int VANILLA_ROWS = 3;
    public static final int MAX_ROWS = 6;

    private static final int VANILLA_SLOTS = VANILLA_ROWS * 9;
    private static final int EXTRA_SLOTS = (MAX_ROWS - VANILLA_ROWS) * 9;

    private final CyberSurvival plugin;
    private final NamespacedKey extraRowsKey;

    /** One shared live inventory per owner, so an owner and a staff viewer always see the same items. */
    private final Map<UUID, Inventory> sessions = new HashMap<>();

    /** Which ender chest block each viewer opened (for the lid animation). */
    private final Map<UUID, Location> openedBlocks = new HashMap<>();

    /** How many players are looking into each ender chest block. */
    private final Map<Location, Integer> blockViewers = new HashMap<>();

    public EnderChestManager(CyberSurvival plugin) {
        this.plugin = plugin;
        this.extraRowsKey = new NamespacedKey(plugin, "enderchest_extra_rows");
    }

    // Rows

    /** Highest cyber.enderchest.rows.N the player has, 3 by default. */
    public int getRows(Player player) {
        for (int rows = MAX_ROWS; rows > VANILLA_ROWS; rows--) {
            if (player.hasPermission("cyber.enderchest.rows." + rows)) {
                return rows;
            }
        }
        return VANILLA_ROWS;
    }

    // Opening

    /** Opens owner's ender chest for viewer. block is the ender chest that was clicked, or null for /enderchest. */
    public void open(Player viewer, Player owner, Block block) {
        Inventory inventory = sessions.computeIfAbsent(owner.getUniqueId(), uuid -> load(owner, viewer));

        viewer.openInventory(inventory);

        // Vanished staff (CyberStaff) open it silently, with no lid animation or sound.
        if (block != null && !viewer.hasMetadata("vanished")) {
            viewer.incrementStatistic(Statistic.ENDERCHEST_OPENED);
            openLid(viewer, block);
        }
    }

    private Inventory load(Player owner, Player viewer) {
        int rows = getRows(owner);

        EnderChestHolder holder = new EnderChestHolder(owner.getUniqueId(), rows);
        Inventory inventory = Bukkit.createInventory(holder, rows * 9,
                viewer.equals(owner) ? Messages.ENDERCHEST_TITLE : Messages.enderChestTitle(owner.getName()));
        holder.setInventory(inventory);

        ItemStack[] contents = new ItemStack[rows * 9];

        ItemStack[] vanilla = owner.getEnderChest().getContents();
        System.arraycopy(vanilla, 0, contents, 0, Math.min(vanilla.length, VANILLA_SLOTS));

        ItemStack[] extra = readExtra(owner);
        System.arraycopy(extra, 0, contents, VANILLA_SLOTS, contents.length - VANILLA_SLOTS);

        inventory.setContents(contents);
        return inventory;
    }

    // Saving

    /** Writes the shared inventory back to the owner's vanilla ender chest and extra rows. */
    public void save(Inventory inventory) {
        if (!(inventory.getHolder() instanceof EnderChestHolder holder)) {
            return;
        }

        Player owner = Bukkit.getPlayer(holder.getOwner());
        if (owner == null) {
            return;
        }

        ItemStack[] contents = inventory.getContents();

        owner.getEnderChest().setContents(Arrays.copyOfRange(contents, 0, VANILLA_SLOTS));

        // Only overwrite the extra rows this inventory shows, keep the hidden ones as they were.
        ItemStack[] extra = readExtra(owner);
        System.arraycopy(contents, VANILLA_SLOTS, extra, 0, contents.length - VANILLA_SLOTS);
        writeExtra(owner, extra);
    }

    /** Called when a viewer closes the menu. */
    public void handleClose(HumanEntity viewer, Inventory inventory) {
        if (!(inventory.getHolder() instanceof EnderChestHolder holder)) {
            return;
        }

        save(inventory);
        closeLid(viewer.getUniqueId());

        // The closing player is still counted as a viewer during the close event.
        boolean othersStillLooking = inventory.getViewers().stream()
                .anyMatch(other -> !other.getUniqueId().equals(viewer.getUniqueId()));

        if (!othersStillLooking) {
            sessions.remove(holder.getOwner(), inventory);
        }
    }

    /** Closes (and so saves) an owner's ender chest for everyone looking at it. */
    public void closeFor(UUID owner) {
        Inventory inventory = sessions.get(owner);
        if (inventory == null) {
            return;
        }

        for (HumanEntity viewer : new ArrayList<>(inventory.getViewers())) {
            viewer.closeInventory();
        }

        save(inventory);
        sessions.remove(owner);
    }

    /** Saves and closes every open ender chest (plugin disable). */
    public void closeAll() {
        for (UUID owner : new ArrayList<>(sessions.keySet())) {
            closeFor(owner);
        }
    }

    // Extra rows storage

    private ItemStack[] readExtra(Player owner) {
        ItemStack[] extra = new ItemStack[EXTRA_SLOTS];

        byte[] bytes = owner.getPersistentDataContainer().get(extraRowsKey, PersistentDataType.BYTE_ARRAY);
        if (bytes == null) {
            return extra;
        }

        ItemStack[] stored = ItemStack.deserializeItemsFromBytes(bytes);
        System.arraycopy(stored, 0, extra, 0, Math.min(stored.length, EXTRA_SLOTS));
        return extra;
    }

    private void writeExtra(Player owner, ItemStack[] extra) {
        PersistentDataContainer data = owner.getPersistentDataContainer();

        boolean empty = Arrays.stream(extra).allMatch(item -> item == null || item.isEmpty());
        if (empty) {
            data.remove(extraRowsKey);
            return;
        }

        ItemStack[] safe = Arrays.stream(extra)
                .map(item -> item == null ? ItemStack.empty() : item)
                .toArray(ItemStack[]::new);

        data.set(extraRowsKey, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(safe));
    }

    // Lid animation

    private void openLid(Player viewer, Block block) {
        Location location = block.getLocation();
        openedBlocks.put(viewer.getUniqueId(), location);

        int viewers = blockViewers.merge(location, 1, Integer::sum);
        if (viewers > 1) {
            return;
        }

        // Live state, not a snapshot: Lidded.open() and close() share an "opened by API" flag on the block entity.
        if (block.getState(false) instanceof EnderChest enderChest) {
            enderChest.open();
        }
        block.getWorld().playSound(location.toCenterLocation(), Sound.BLOCK_ENDER_CHEST_OPEN,
                SoundCategory.BLOCKS, 0.5f, 0.9f + (float) Math.random() * 0.1f);
    }

    private void closeLid(UUID viewer) {
        Location location = openedBlocks.remove(viewer);
        if (location == null) {
            return;
        }

        Integer viewers = blockViewers.computeIfPresent(location, (key, count) -> count > 1 ? count - 1 : null);
        if (viewers != null) {
            return;
        }

        Block block = location.getBlock();
        if (block.getState(false) instanceof EnderChest enderChest) {
            enderChest.close();
        }
        block.getWorld().playSound(location.toCenterLocation(), Sound.BLOCK_ENDER_CHEST_CLOSE,
                SoundCategory.BLOCKS, 0.5f, 0.9f + (float) Math.random() * 0.1f);
    }
}
