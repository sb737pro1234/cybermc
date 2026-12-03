package me.sbpro.cyberstaff.rollback.menu;

import me.sbpro.cyberstaff.rollback.Backup;
import me.sbpro.cyberstaff.util.EscBack;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * One backup (6 rows):
 *
 *   Rows 1-3: main inventory    Row 4: hotbar
 *   Row 5: helmet, chestplate, leggings, boots, off hand
 *   Row 6: 45 back, 47 export to shulkers, 48 overwrite inventory, 49 teleport, 50 ender chest,
 *          51 restore health and hunger, 52 restore XP
 *
 * Staff who can restore can take copies of items out of slots 0-40.
 */
public final class RollbackBackupHolder implements InventoryHolder, EscBack {

    public static final int LAST_ITEM_SLOT = 40;
    public static final int SLOT_BACK = 45;
    public static final int SLOT_SHULKERS = 47;
    public static final int SLOT_OVERWRITE = 48;
    public static final int SLOT_TELEPORT = 49;
    public static final int SLOT_ENDER_CHEST = 50;
    public static final int SLOT_HEALTH = 51;
    public static final int SLOT_XP = 52;

    private final RollbackMenus menus;
    private final RollbackTarget target;
    private final Backup backup;
    private final Backup.Items items;
    private final int listPage;
    private Inventory inventory;

    RollbackBackupHolder(RollbackMenus menus, RollbackTarget target, Backup backup, Backup.Items items, int listPage) {
        this.menus = menus;
        this.target = target;
        this.backup = backup;
        this.items = items;
        this.listPage = listPage;
    }

    public RollbackTarget target() {
        return target;
    }

    public Backup backup() {
        return backup;
    }

    /** The backup's items as saved (taking items out of the menu doesn't change these). */
    public Backup.Items items() {
        return items;
    }

    public int listPage() {
        return listPage;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** Esc: back to the list of backups. */
    @Override
    public void onEsc(Player player) {
        menus.openList(player, target, backup.type(), listPage);
    }
}
