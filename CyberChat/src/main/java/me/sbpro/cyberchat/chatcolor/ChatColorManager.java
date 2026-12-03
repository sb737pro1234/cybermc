package me.sbpro.cyberchat.chatcolor;

import me.sbpro.cyberchat.CyberChat;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Each player's chat colour in chatcolors.yml:
 * players.&lt;uuid&gt;.color (preset name), .custom (#RRGGBB, overrides the preset) and .bold.
 * Every change is saved straight away.
 */
public class ChatColorManager {

    private final CyberChat plugin;
    private final File file;
    private FileConfiguration config;

    public ChatColorManager(CyberChat plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "chatcolors.yml");

        plugin.getDataFolder().mkdirs();
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create chatcolors.yml!", e);
            }
        }
        reload();
    }

    public void reload() {
        config = YamlConfiguration.loadConfiguration(file);
    }

    private static String path(UUID uuid, String key) {
        return "players." + uuid + "." + key;
    }

    public PlayerChatColor getColor(UUID uuid) {
        String stored = config.getString(path(uuid, "color"));
        if (stored == null) {
            return PlayerChatColor.WHITE;
        }
        try {
            return PlayerChatColor.valueOf(stored.toUpperCase());
        } catch (IllegalArgumentException exception) {
            return PlayerChatColor.WHITE;
        }
    }

    /** Picking a preset colour clears any custom hex colour. */
    public void setColor(UUID uuid, PlayerChatColor color) {
        config.set(path(uuid, "color"), color.name());
        config.set(path(uuid, "custom"), null);
        save();
    }

    /** The player's custom hex colour, or null if they haven't set one. */
    public TextColor getCustomColor(UUID uuid) {
        return parseHex(config.getString(path(uuid, "custom")));
    }

    public void setCustomColor(UUID uuid, TextColor color) {
        config.set(path(uuid, "custom"), color.asHexString().toUpperCase());
        save();
    }

    public boolean isBold(UUID uuid) {
        return config.getBoolean(path(uuid, "bold"), false);
    }

    public void setBold(UUID uuid, boolean bold) {
        config.set(path(uuid, "bold"), bold);
        save();
    }

    /** Parses "#RRGGBB" or "RRGGBB". Returns null when it isn't a valid hex colour. */
    public static TextColor parseHex(String input) {
        if (input == null) {
            return null;
        }
        String hex = input.trim();
        if (!hex.startsWith("#")) {
            hex = "#" + hex;
        }
        if (!hex.matches("#[0-9a-fA-F]{6}")) {
            return null;
        }
        return TextColor.fromHexString(hex);
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save chatcolors.yml!", e);
        }
    }
}
