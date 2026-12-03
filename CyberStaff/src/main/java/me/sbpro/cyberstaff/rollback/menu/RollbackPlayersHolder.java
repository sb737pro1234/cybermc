package me.sbpro.cyberstaff.rollback.menu;

import me.sbpro.cyberstaff.rollback.BackupStorage;
import me.sbpro.cyberstaff.util.EscBack;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;
import java.util.UUID;

/** The /inventoryrollback player list. Bottom row: 45 previous, 47 find player, 49 page, 53 next. */
public final class RollbackPlayersHolder implements InventoryHolder, EscBack {

    public static final int PER_PAGE = 45;
    public static final int SLOT_PREVIOUS = 45;
    public static final int SLOT_SEARCH = 47;
    public static final int SLOT_PAGE = 49;
    public static final int SLOT_NEXT = 53;

    /** @param summary their backups, or null if they have none yet */
    public record Entry(UUID uuid, String name, boolean online, BackupStorage.Summary summary) {
    }

    private final int page;
    private final List<Entry> players;
    private final Runnable back;
    private Inventory inventory;

    RollbackPlayersHolder(int page, List<Entry> players, Runnable back) {
        this.page = page;
        this.players = players;
        this.back = back;
    }

    public int page() {
        return page;
    }

    public int lastPage() {
        return Math.max(0, (players.size() - 1) / PER_PAGE);
    }

    public Runnable back() {
        return back;
    }

    public Entry playerAt(int slot) {
        int index = page * PER_PAGE + slot;
        return slot >= 0 && slot < PER_PAGE && index < players.size() ? players.get(index) : null;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** Esc: back to the staff hub when opened from there. */
    @Override
    public void onEsc(Player player) {
        if (back != null) {
            back.run();
        }
    }
}
