package me.sbpro.cyberstaff.sus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class SusConfirmHolder
        implements InventoryHolder, me.sbpro.cyberstaff.util.EscBack {

    private final SusPlayer player;
    private final SusNote note;
    private final Inventory inventory;

    public SusConfirmHolder(
            SusPlayer player,
            SusNote note
    ) {
        this.player = player;
        this.note = note;
        this.inventory = null;
    }

    public SusPlayer player() {
        return player;
    }

    public SusNote note() {
        return note;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** Esc: same as the Back button. */
    @Override
    public void onEsc(org.bukkit.entity.Player player) {
        org.bukkit.plugin.java.JavaPlugin.getPlugin(me.sbpro.cyberstaff.CyberStaff.class).getSusMenus().openNoteMenu(player, this.player, SusNoteMenuHolder.Mode.REMOVE);
    }
}
