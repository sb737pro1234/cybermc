package me.sbpro.cyberstaff.rollback;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.Map;

/** rollback.yml: how many backups to keep, empty inventories and how times are shown. */
public final class RollbackConfig {

    private final JavaPlugin plugin;
    private final Map<LogType, Integer> maxSaves = new EnumMap<>(LogType.class);
    private boolean saveEmpty = true;
    private DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm:ss a");

    public RollbackConfig(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "rollback.yml");
        if (!file.exists()) {
            plugin.saveResource("rollback.yml", false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

        // Anything missing from the server's file uses the built-in values.
        InputStream builtIn = plugin.getResource("rollback.yml");
        if (builtIn != null) {
            config.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(builtIn, StandardCharsets.UTF_8)));
        }

        for (LogType type : LogType.values()) {
            maxSaves.put(type, Math.max(1, config.getInt("max-saves." + type.configKey(), 10)));
        }
        saveEmpty = config.getBoolean("save-empty-inventories", true);

        ZoneId zone;
        try {
            zone = ZoneId.of(config.getString("time-zone", "Europe/London"));
        } catch (RuntimeException exception) {
            plugin.getLogger().warning("rollback.yml: unknown time-zone '" + config.getString("time-zone") + "', using UTC.");
            zone = ZoneId.of("UTC");
        }
        try {
            timeFormat = DateTimeFormatter.ofPattern(config.getString("time-format", "dd/MM/yyyy hh:mm:ss a")).withZone(zone);
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("rollback.yml: invalid time-format, using dd/MM/yyyy hh:mm:ss a.");
            timeFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm:ss a").withZone(zone);
        }
    }

    public int maxSaves(LogType type) {
        return maxSaves.getOrDefault(type, 10);
    }

    public boolean saveEmptyInventories() {
        return saveEmpty;
    }

    public String formatTime(long timestamp) {
        return timeFormat.format(Instant.ofEpochMilli(timestamp));
    }
}
