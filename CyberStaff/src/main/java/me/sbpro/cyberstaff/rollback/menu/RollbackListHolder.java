package me.sbpro.cyberstaff.rollback.menu;

import me.sbpro.cyberstaff.rollback.LogType;
import me.sbpro.cyberstaff.util.EscBack;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;

/** One type of a player's backups, newest first. Bottom row: 45 previous, 48 back, 49 page, 53 next. */
public final class RollbackListHolder implements InventoryHolder, EscBack {

    public static final int PER_PAGE = 45;
    public static final int SLOT_PREVIOUS = 45;
    public static final int SLOT_BACK = 48;
    public static final int SLOT_PAGE = 49;
    public static final int SLOT_NEXT = 53;

    private final RollbackMenus menus;
    private final RollbackTarget target;
    private final LogType type;
    private final int page;
    private final List<Long> timestamps;
    private Inventory inventory;

    RollbackListHolder(RollbackMenus menus, RollbackTarget target, LogType type, int page, List<Long> timestamps) {
        this.menus = menus;
        this.target = target;
        this.type = type;
        this.page = page;
        this.timestamps = timestamps;
    }

    public RollbackTarget target() {
        return target;
    }

    public LogType type() {
        return type;
    }

    public int page() {
        return page;
    }

    public int lastPage() {
        return Math.max(0, (timestamps.size() - 1) / PER_PAGE);
    }

    /** @return the backup time in that slot, or null */
    public Long timestampAt(int slot) {
        int index = page * PER_PAGE + slot;
        return slot >= 0 && slot < PER_PAGE && index < timestamps.size() ? timestamps.get(index) : null;
    }

    List<Long> onPage() {
        int from = Math.min(page * PER_PAGE, timestamps.size());
        return timestamps.subList(from, Math.min(from + PER_PAGE, timestamps.size()));
    }

    int count() {
        return timestamps.size();
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** Esc: back to their backup types. */
    @Override
    public void onEsc(Player player) {
        menus.openTypes(player, target);
    }
}
