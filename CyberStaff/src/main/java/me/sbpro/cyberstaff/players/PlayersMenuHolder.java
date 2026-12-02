package me.sbpro.cyberstaff.players;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;
import java.util.UUID;

/** The /players list. Bottom row: 45 previous, 47 add SUS reason, 48 sort, 49 page, 51 take action, 53 next. */
public final class PlayersMenuHolder implements InventoryHolder, me.sbpro.cyberstaff.util.EscBack {

    public static final int PER_PAGE = 45;
    public static final int SLOT_PREVIOUS = 45;
    public static final int SLOT_ADD_SUS = 47;
    public static final int SLOT_SORT = 48;
    public static final int SLOT_PAGE = 49;
    public static final int SLOT_TAKE_ACTION = 51;
    public static final int SLOT_NEXT = 53;

    /** @param clean online, with no SUS reasons, reports or flags (shown grey at the bottom) */
    public record Entry(UUID uuid, String name, boolean clean) {
    }

    private final int page;
    private final List<Entry> players;
    private Inventory inventory;

    public PlayersMenuHolder(int page, List<Entry> players) {
        this.page = page;
        this.players = players;
    }

    public int page() {
        return page;
    }

    public int lastPage() {
        return Math.max(0, (players.size() - 1) / PER_PAGE);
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

    /** Esc: back to the staff hub. */
    @Override
    public void onEsc(org.bukkit.entity.Player player) {
        org.bukkit.plugin.java.JavaPlugin.getPlugin(me.sbpro.cyberstaff.CyberStaff.class).getStaffHub().open(player);
    }
}
