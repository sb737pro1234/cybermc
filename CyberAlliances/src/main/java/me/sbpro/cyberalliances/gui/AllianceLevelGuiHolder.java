package me.sbpro.cyberalliances.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class AllianceLevelGuiHolder implements InventoryHolder {
    private final String allianceName;

    public AllianceLevelGuiHolder(String allianceName) {
        this.allianceName = allianceName;
    }

    public String getAllianceName() {
        return this.allianceName;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}

