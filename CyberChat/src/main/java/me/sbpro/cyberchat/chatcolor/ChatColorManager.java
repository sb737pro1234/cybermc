package me.sbpro.cyberchat.chatcolor;

import me.sbpro.cyberchat.CyberChat;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public class ChatColorManager {

    private final CyberChat plugin;

    private File file;
    private FileConfiguration config;

    public ChatColorManager(CyberChat plugin) {
        this.plugin = plugin;

        setupFile();
    }

    private void setupFile() {

        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        file = new File(
                plugin.getDataFolder(),
                "chatcolors.yml"
        );

        if (!file.exists()) {

            try {
                file.createNewFile();
            } catch (IOException e) {

                plugin.getLogger().severe(
                        "Could not create chatcolors.yml!"
                );

                e.printStackTrace();
            }
        }

        config =
                YamlConfiguration.loadConfiguration(file);
    }

    public PlayerChatColor getColor(UUID uuid) {

        String stored =
                config.getString(
                        "players." + uuid + ".color"
                );

        if (stored == null) {
            return PlayerChatColor.WHITE;
        }

        try {

            return PlayerChatColor.valueOf(
                    stored.toUpperCase()
            );

        } catch (IllegalArgumentException exception) {

            return PlayerChatColor.WHITE;
        }
    }

    public void setColor(
            UUID uuid,
            PlayerChatColor color
    ) {

        config.set(
                "players." + uuid + ".color",
                color.name()
        );

        /*
         * Picking a preset colour clears
         * any custom hex colour.
         */
        config.set(
                "players." + uuid + ".custom",
                null
        );

        save();
    }

    /**
     * The player's custom hex colour,
     * or null if they haven't set one.
     */
    public TextColor getCustomColor(UUID uuid) {

        return parseHex(
                config.getString(
                        "players." + uuid + ".custom"
                )
        );
    }

    public void setCustomColor(
            UUID uuid,
            TextColor color
    ) {

        config.set(
                "players." + uuid + ".custom",
                color.asHexString().toUpperCase()
        );

        save();
    }

    /**
     * Parses "#RRGGBB" or "RRGGBB".
     * Returns null when it isn't a valid hex colour.
     */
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

    public boolean isBold(UUID uuid) {

        return config.getBoolean(
                "players." + uuid + ".bold",
                false
        );
    }

    public void setBold(
            UUID uuid,
            boolean bold
    ) {

        config.set(
                "players." + uuid + ".bold",
                bold
        );

        save();
    }

    private void save() {

        try {

            config.save(file);

        } catch (IOException e) {

            plugin.getLogger().severe(
                    "Could not save chatcolors.yml!"
            );

            e.printStackTrace();
        }
    }

    public void reload() {

        config =
                YamlConfiguration.loadConfiguration(file);
    }
}