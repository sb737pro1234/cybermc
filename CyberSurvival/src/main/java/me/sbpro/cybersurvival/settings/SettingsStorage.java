package me.sbpro.cybersurvival.settings;

import me.sbpro.cybersurvival.CyberSurvival;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Single shared copy of settings/data/settings.yml.
 *
 * Every settings manager used to load its own copy of this file and then
 * save the whole thing, which meant one manager could overwrite another
 * manager's changes. They now all share this one configuration object.
 *
 * Toggles are stored as players.&lt;uuid&gt;.&lt;key&gt;: "enabled" / "disabled".
 */
public class SettingsStorage {

    private final Logger logger;
    private final File file;
    private final FileConfiguration config;

    public SettingsStorage(CyberSurvival plugin) {
        this.logger = plugin.getLogger();

        File folder = new File(plugin.getDataFolder(), "settings/data");
        folder.mkdirs();

        file = new File(folder, "settings.yml");
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Could not create settings.yml", e);
            }
        }

        config = YamlConfiguration.loadConfiguration(file);
    }

    public File getFile() {
        return file;
    }

    public FileConfiguration getConfig() {
        return config;
    }

    /**
     * Whether a player's toggle is on. A player without a saved value gets the default,
     * which is written to the file straight away.
     */
    public boolean isEnabled(UUID uuid, String key, boolean defaultEnabled) {
        String path = path(uuid, key);
        if (!config.contains(path)) {
            config.set(path, value(defaultEnabled));
            save();
            return defaultEnabled;
        }
        return config.getString(path).equalsIgnoreCase("enabled");
    }

    /** Saves a player's toggle. */
    public void setEnabled(UUID uuid, String key, boolean enabled) {
        config.set(path(uuid, key), value(enabled));
        save();
    }

    public void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not save settings.yml", e);
        }
    }

    private static String path(UUID uuid, String key) {
        return "players." + uuid + "." + key;
    }

    private static String value(boolean enabled) {
        return enabled ? "enabled" : "disabled";
    }
}
