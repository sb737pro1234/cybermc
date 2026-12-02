package me.sbpro.cyberstaff.players;

import org.bukkit.Material;

/** How the /players list is ordered (picked in the sort hopper, remembered per staff member until restart). */
public enum PlayersSort {

    LIKELIHOOD("Cheating Likelihood", "Highest cheating likelihood first.", Material.REDSTONE),
    FLAGS("Most Flags", "Most anticheat flags first.", Material.COMPASS),
    REPORTS("Most Reports", "Most player reports first.", Material.WRITABLE_BOOK),
    NAME("Name A-Z", "Alphabetical.", Material.NAME_TAG),
    ONLINE("Online First", "Online players first, then by likelihood.", Material.LIME_DYE);

    private final String label;
    private final String description;
    private final Material icon;

    PlayersSort(String label, String description, Material icon) {
        this.label = label;
        this.description = description;
        this.icon = icon;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }

    public Material icon() {
        return icon;
    }
}
