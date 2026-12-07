package me.sbpro.cyberevents.warzone;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

import org.bukkit.configuration.file.YamlConfiguration;

import me.sbpro.cyberevents.CyberEvents;

/** Holds the warzone safe zone and saves it to warzone.yml. */
public final class SafeZoneManager {

    private final CyberEvents plugin;
    private final File file;

    private SafeZone zone;

    public SafeZoneManager(CyberEvents plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "warzone.yml");
        load();
    }

    /** The safe zone, or null if it hasn't been set with the wand yet. */
    public SafeZone zone() {
        return zone;
    }

    public void setZone(SafeZone zone) {
        this.zone = zone;
        save();
    }

    private void load() {
        if (!file.exists()) return;

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        String world = yaml.getString("safe-zone.world");
        if (world == null) return;

        zone = new SafeZone(world,
                yaml.getInt("safe-zone.min-x"), yaml.getInt("safe-zone.min-z"),
                yaml.getInt("safe-zone.max-x"), yaml.getInt("safe-zone.max-z"));
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(java.util.List.of(
                "The warzone safe zone. Set it in-game with /event admin warzonewand.",
                "It covers the full world height between these X/Z block coordinates (inclusive)."));

        if (zone != null) {
            yaml.set("safe-zone.world", zone.world());
            yaml.set("safe-zone.min-x", zone.minX());
            yaml.set("safe-zone.min-z", zone.minZ());
            yaml.set("safe-zone.max-x", zone.maxX());
            yaml.set("safe-zone.max-z", zone.maxZ());
        }

        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Couldn't save warzone.yml", e);
        }
    }
}
