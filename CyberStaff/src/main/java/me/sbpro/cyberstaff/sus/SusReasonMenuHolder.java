package me.sbpro.cyberstaff.sus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.Map;

/** "Add SUS reason" menu: listed reasons in slots 0-44, Back and Other in the bottom row. */
public final class SusReasonMenuHolder
        implements InventoryHolder {

    public static final int SLOT_BACK = 48;
    public static final int SLOT_OTHER = 50;

    private final SusPlayer player;
    private final Map<Integer, String> reasons;

    public SusReasonMenuHolder(
            SusPlayer player,
            Map<Integer, String> reasons
    ) {
        this.player = player;
        this.reasons = reasons;
    }

    public SusPlayer player() {
        return player;
    }

    /** The reason shown in this slot, or null. */
    public String reasonAt(int slot) {
        return reasons.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
