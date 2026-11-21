package me.sbpro.cybereconomyplus.util;

import java.util.List;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomyplus.Messages;

/**
 * The standard Cyber confirm menu (same as CyberHomes / CyberCoins): 27 slots,
 * cancel (red pane, 10) | what you're confirming (13) | confirm (green pane, 16).
 * Used for /pay, /ah sell and buying a listing. Confirm only runs once.
 */
public final class ConfirmMenu implements InventoryHolder {

    public static final int SIZE = 27;
    public static final int CANCEL_SLOT = 10;
    public static final int ITEM_SLOT = 13;
    public static final int CONFIRM_SLOT = 16;

    private final Inventory inventory;
    private final Runnable onConfirm;
    private final Runnable onCancel;
    private boolean used;

    private ConfirmMenu(Component title, ItemStack display, List<Component> confirmLore, List<Component> cancelLore,
                        Runnable onConfirm, Runnable onCancel) {
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
        this.inventory = Bukkit.createInventory(this, SIZE, title);

        inventory.setItem(CANCEL_SLOT, MenuItems.item(Material.RED_STAINED_GLASS_PANE, Messages.CONFIRM_MENU_CANCEL, cancelLore));
        inventory.setItem(ITEM_SLOT, display);
        inventory.setItem(CONFIRM_SLOT, MenuItems.item(Material.GREEN_STAINED_GLASS_PANE, Messages.CONFIRM_MENU_CONFIRM, confirmLore));
    }

    public static void open(Player player, Component title, ItemStack display, List<Component> confirmLore,
                            List<Component> cancelLore, Runnable onConfirm, Runnable onCancel) {
        player.openInventory(new ConfirmMenu(title, display, confirmLore, cancelLore, onConfirm, onCancel).getInventory());
    }

    /** Runs the confirm action the first time only. */
    void confirm() {
        if (used) return;
        used = true;
        onConfirm.run();
    }

    void cancel() {
        if (used) return;
        used = true;
        onCancel.run();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
