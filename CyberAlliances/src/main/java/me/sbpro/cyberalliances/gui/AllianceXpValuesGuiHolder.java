package me.sbpro.cyberalliances.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class AllianceXpValuesGuiHolder implements InventoryHolder {
    private final String allianceName;
    private final int page;

    public AllianceXpValuesGuiHolder(String allianceName, int page) {
        this.allianceName = allianceName;
        this.page = page;
    }

    public String getAllianceName() {
        return this.allianceName;
    }

    public int getPage() {
        return this.page;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}

