package me.sbpro.cyberstaff.sus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;

/**
 * Picks one of a player's SUS notes, either to remove it or to change
 * your confidence in it. Notes fill slots 0-44, Back is slot 49.
 */
public final class SusNoteMenuHolder
        implements InventoryHolder, me.sbpro.cyberstaff.util.EscBack {

    public static final int SLOT_BACK = 49;

    public enum Mode {
        REMOVE,
        CONFIDENCE
    }

    private final SusPlayer player;
    private final Mode mode;
    private final List<SusNote> notes;

    public SusNoteMenuHolder(
            SusPlayer player,
            Mode mode,
            List<SusNote> notes
    ) {
        this.player = player;
        this.mode = mode;
        this.notes = List.copyOf(notes);
    }

    public SusPlayer player() {
        return player;
    }

    public Mode mode() {
        return mode;
    }

    public SusNote noteAt(int slot) {
        return slot >= 0 && slot < notes.size() ? notes.get(slot) : null;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }

    /** Esc: same as the Back button. */
    @Override
    public void onEsc(org.bukkit.entity.Player player) {
        org.bukkit.plugin.java.JavaPlugin.getPlugin(me.sbpro.cyberstaff.CyberStaff.class).getSusMenus().openPlayerDialog(player, this.player);
    }
}
