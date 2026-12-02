package me.sbpro.cyberstaff.sus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.Map;

/** "Add SUS reason" menu (2 rows): the SUS reasons in the top row, Back and Other underneath. */
public final class SusReasonMenuHolder
        implements InventoryHolder {

    public static final int SLOT_BACK = 12;
    public static final int SLOT_OTHER = 14;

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
