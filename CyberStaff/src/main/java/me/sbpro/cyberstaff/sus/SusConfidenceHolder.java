package me.sbpro.cyberstaff.sus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * Hopper menu with 5 glass panes (red 1/5 -> green 5/5).
 *
 * existing == null  -> picking a pane adds a new note with this reason
 * existing != null  -> picking a pane changes that note's confidence
 */
public final class SusConfidenceHolder
        implements InventoryHolder, me.sbpro.cyberstaff.util.EscBack {

    private final SusPlayer player;
    private final String reason;
    private final SusNote existing;

    public SusConfidenceHolder(
            SusPlayer player,
            String reason,
            SusNote existing
    ) {
        this.player = player;
        this.reason = reason;
        this.existing = existing;
    }

    public SusPlayer player() {
        return player;
    }

    public String reason() {
        return reason;
    }

    public SusNote existing() {
        return existing;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }

    /** Esc: same as the Back button. */
    @Override
    public void onEsc(org.bukkit.entity.Player player) {
        SusMenus menus = org.bukkit.plugin.java.JavaPlugin.getPlugin(me.sbpro.cyberstaff.CyberStaff.class).getSusMenus();
        if (existing != null) {
            menus.openNoteMenu(player, this.player, SusNoteMenuHolder.Mode.CONFIDENCE);
        } else {
            menus.openAddReasonMenu(player, this.player);
        }
    }
}
