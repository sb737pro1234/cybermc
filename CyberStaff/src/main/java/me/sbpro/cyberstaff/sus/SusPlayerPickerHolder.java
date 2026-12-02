package me.sbpro.cyberstaff.sus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;

/**
 * "Add SUS note" step 1: pick an online player.
 * Heads fill slots 0-44; 45 = previous page, 49 = back to /sus, 53 = next page.
 */
public final class SusPlayerPickerHolder
        implements InventoryHolder, me.sbpro.cyberstaff.util.EscBack {

    public static final int PER_PAGE = 45;
    public static final int SLOT_PREVIOUS = 45;
    public static final int SLOT_BACK = 49;
    public static final int SLOT_NEXT = 53;

    private final int page;
    private final List<SusPlayer> players;

    public SusPlayerPickerHolder(int page, List<SusPlayer> players) {
        this.page = page;
        this.players = List.copyOf(players);
    }

    public int page() {
        return page;
    }

    public int lastPage() {
        return Math.max(0, (players.size() - 1) / PER_PAGE);
    }

    public SusPlayer playerAt(int slot) {
        if (slot < 0 || slot >= PER_PAGE) {
            return null;
        }
        int index = page * PER_PAGE + slot;
        return index < players.size() ? players.get(index) : null;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }

    /** Esc: same as the Back button. */
    @Override
    public void onEsc(org.bukkit.entity.Player player) {
        org.bukkit.plugin.java.JavaPlugin.getPlugin(me.sbpro.cyberstaff.CyberStaff.class).getPlayersMenus().openList(player, 0);
    }
}
