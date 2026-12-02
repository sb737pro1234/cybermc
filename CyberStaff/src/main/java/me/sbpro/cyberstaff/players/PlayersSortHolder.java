package me.sbpro.cyberstaff.players;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/** The sort hopper: slot N = PlayersSort.values()[N]. */
public final class PlayersSortHolder implements InventoryHolder {

    private Inventory inventory;

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    public PlayersSort sortAt(int slot) {
        PlayersSort[] values = PlayersSort.values();
        return slot >= 0 && slot < values.length ? values[slot] : null;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
