package me.sbpro.cybersurvival.commands.enderchest;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

/** Marks a CyberSurvival ender chest and remembers whose it is and how many rows it was opened with. */
public final class EnderChestHolder implements InventoryHolder {

    private final UUID owner;
    private final int rows;
    private Inventory inventory;

    public EnderChestHolder(UUID owner, int rows) {
        this.owner = owner;
        this.rows = rows;
    }

    public UUID getOwner() {
        return owner;
    }

    public int getRows() {
        return rows;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
