package me.sbpro.cyberprofiles.friends;

import me.sbpro.cyberprofiles.CyberProfiles;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * Per-player friend settings in friendsettings.yml. Everything is on by default,
 * and only values that differ from the default are stored.
 * Also used by CyberSurvival's /settings "Friends" section.
 */
public class FriendSettingsManager {

    public enum FriendSetting {
        REQUESTS("requests", "Friend Requests", "Let players send you friend requests."),
        NOTIFICATIONS("notifications", "Friend Notifications", "See when your friends join, leave or die."),
        FRIENDLY_FIRE("friendly-fire", "Friendly Fire", "Allow hitting between you and your friends.");

        private final String key;
        private final String label;
        private final String description;

        FriendSetting(String key, String label, String description) {
            this.key = key;
            this.label = label;
            this.description = description;
        }

        public String label() {
            return label;
        }

        public String description() {
            return description;
        }
    }

    private final CyberProfiles plugin;

    private File file;
    private FileConfiguration config;

    public FriendSettingsManager(CyberProfiles plugin) {
        this.plugin = plugin;

        setupFile();
    }

    private void setupFile() {

        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        file = new File(plugin.getDataFolder(), "friendsettings.yml");

        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create friendsettings.yml!");
                e.printStackTrace();
            }
        }

        config = YamlConfiguration.loadConfiguration(file);
    }

    public boolean isEnabled(UUID uuid, FriendSetting setting) {
        return config.getBoolean("players." + uuid + "." + setting.key, true);
    }

    /** Flips the setting and returns the new state. */
    public boolean toggle(UUID uuid, FriendSetting setting) {

        boolean enabled = !isEnabled(uuid, setting);

        config.set("players." + uuid + "." + setting.key, enabled ? null : false);

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save friendsettings.yml!");
            e.printStackTrace();
        }

        return enabled;
    }
}
