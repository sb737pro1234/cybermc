package me.sbpro.cyberstaff.rollback;

import org.bukkit.Material;

/**
 * When a backup was taken. {@code folder} is the backups/ sub-folder (the same names InventoryRollbackPlus used,
 * so its old backups still load) and {@code configKey} is the max-saves key in rollback.yml.
 */
public enum LogType {

    DEATH("deaths", "death", "Deaths", Material.SKELETON_SKULL),
    JOIN("joins", "join", "Joins", Material.LIME_DYE),
    QUIT("quits", "quit", "Quits", Material.RED_DYE),
    WORLD_CHANGE("worldChanges", "world-change", "World Changes", Material.GRASS_BLOCK),
    FORCE("force", "force", "Force Saves", Material.CHEST);

    private final String folder;
    private final String configKey;
    private final String label;
    private final Material icon;

    LogType(String folder, String configKey, String label, Material icon) {
        this.folder = folder;
        this.configKey = configKey;
        this.label = label;
        this.icon = icon;
    }

    public String folder() {
        return folder;
    }

    public String configKey() {
        return configKey;
    }

    /** Plural, for buttons: "Deaths". */
    public String label() {
        return label;
    }

    public Material icon() {
        return icon;
    }
}
