package me.sbpro.cyberstaff.rollback.menu;

import me.sbpro.cyberstaff.util.EscBack;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/** A backup's ender chest (4 rows): rows 1-3 the items, then 27 back and 31 restore ender chest. */
public final class RollbackEnderChestHolder implements InventoryHolder, EscBack {

    public static final int SIZE = 36;
    public static final int ITEM_SLOTS = 27;
    public static final int SLOT_BACK = 27;
    public static final int SLOT_RESTORE = 31;

    private final RollbackMenus menus;
    private final RollbackBackupHolder backup;
    private Inventory inventory;

    RollbackEnderChestHolder(RollbackMenus menus, RollbackBackupHolder backup) {
        this.menus = menus;
        this.backup = backup;
    }

    /** The backup this ender chest is from. */
    public RollbackBackupHolder backup() {
        return backup;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** Esc: back to the backup. */
    @Override
    public void onEsc(Player player) {
        menus.showBackup(player, backup.target(), backup.backup(), backup.items(), backup.listPage());
    }
}
