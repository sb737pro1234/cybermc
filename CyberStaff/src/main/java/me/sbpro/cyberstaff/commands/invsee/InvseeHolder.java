package me.sbpro.cyberstaff.commands.invsee;

import me.sbpro.cyberstaff.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Objects;
import java.util.UUID;

/**
 * The /invsee menu (6 rows):
 *
 *   Row 1: helmet, chestplate, leggings, boots | 4 fillers | off hand
 *   Row 2: fillers
 *   Row 3: hotbar
 *   Rows 4-6: main inventory
 *
 * It's a copy of the target's inventory, kept in sync every tick by {@link #sync()}:
 * slots the viewer changed are written to the target, slots the target changed are copied into the menu.
 */
public final class InvseeHolder implements InventoryHolder {

    public static final int SIZE = 54;

    /** Menu slot -> PlayerInventory slot (-1 = filler). */
    private static final int[] PLAYER_SLOT = new int[SIZE];

    static {
        java.util.Arrays.fill(PLAYER_SLOT, -1);
        PLAYER_SLOT[0] = 39; // helmet
        PLAYER_SLOT[1] = 38; // chestplate
        PLAYER_SLOT[2] = 37; // leggings
        PLAYER_SLOT[3] = 36; // boots
        PLAYER_SLOT[8] = 40; // off hand
        for (int i = 0; i < 9; i++) {
            PLAYER_SLOT[18 + i] = i;      // hotbar
        }
        for (int i = 9; i < 36; i++) {
            PLAYER_SLOT[18 + i] = i;      // main inventory (27-53)
        }
    }

    private final UUID target;
    private final boolean canEdit;
    private final Inventory inventory;

    /** What each slot held at the last sync, to tell who changed it. */
    private final ItemStack[] lastSynced = new ItemStack[SIZE];

    public InvseeHolder(Player target, boolean canEdit) {
        this.target = target.getUniqueId();
        this.canEdit = canEdit;
        this.inventory = Bukkit.createInventory(this, SIZE, Messages.invseeTitle(target.getName()));

        ItemStack filler = filler();
        PlayerInventory source = target.getInventory();
        for (int slot = 0; slot < SIZE; slot++) {
            if (PLAYER_SLOT[slot] < 0) {
                inventory.setItem(slot, filler);
            } else {
                ItemStack item = copy(source.getItem(PLAYER_SLOT[slot]));
                inventory.setItem(slot, item);
                lastSynced[slot] = copy(item);
            }
        }
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public boolean canEdit() {
        return canEdit;
    }

    public static boolean isFiller(int slot) {
        return slot >= 0 && slot < SIZE && PLAYER_SLOT[slot] < 0;
    }

    /** @return the target, or null if they went offline. */
    public Player target() {
        return Bukkit.getPlayer(target);
    }

    /**
     * Viewer changes win over the last sync; otherwise the target's current item is copied in.
     * @return false if the target is offline (menu should close).
     */
    public boolean sync() {
        Player player = target();
        if (player == null) {
            return false;
        }
        PlayerInventory source = player.getInventory();

        for (int slot = 0; slot < SIZE; slot++) {
            int playerSlot = PLAYER_SLOT[slot];
            if (playerSlot < 0) {
                continue;
            }
            ItemStack inMenu = copy(inventory.getItem(slot));
            ItemStack onPlayer = copy(source.getItem(playerSlot));

            if (canEdit && !Objects.equals(inMenu, lastSynced[slot])) {
                source.setItem(playerSlot, copy(inMenu));
                lastSynced[slot] = inMenu;
            } else if (!Objects.equals(onPlayer, lastSynced[slot]) || !Objects.equals(inMenu, onPlayer)) {
                inventory.setItem(slot, copy(onPlayer));
                lastSynced[slot] = onPlayer;
            }
        }
        return true;
    }

    private static ItemStack copy(ItemStack item) {
        return item == null || item.getType().isAir() ? null : item.clone();
    }

    /** Hidden tooltip, so it never stacks with a normal gray pane. */
    private static ItemStack filler() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        meta.setHideTooltip(true);
        item.setItemMeta(meta);
        return item;
    }
}
