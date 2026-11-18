package me.sbpro.cyberrtp.config;

import java.util.EnumMap;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;

import me.sbpro.cyberrtp.CyberRTP;

/** Loads and saves config.yml (RTP areas per dimension + countdown settings). */
public final class RtpConfigManager {
    private final CyberRTP plugin;
    private final Map<RtpDimension, DimensionSettings> settings = new EnumMap<>(RtpDimension.class);
    private int countdownSeconds;
    private double moveCancelDistance;
    private int maxLocationAttempts;

    public RtpConfigManager(CyberRTP plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        for (RtpDimension dimension : RtpDimension.values()) {
            String path = "dimensions." + dimension.key();
            settings.put(dimension, new DimensionSettings(
                    config.getBoolean(path + ".enabled", true),
                    config.getString(path + ".world", dimension.defaultWorld()),
                    config.getInt(path + ".min-x", -5000),
                    config.getInt(path + ".max-x", 5000),
                    config.getInt(path + ".min-z", -5000),
                    config.getInt(path + ".max-z", 5000),
                    config.getInt(path + ".min-y", dimension == RtpDimension.NETHER ? 32 : 0),
                    config.getInt(path + ".max-y", dimension == RtpDimension.NETHER ? 120 : 320)
            ));
        }

        countdownSeconds = config.getInt("teleport.countdown-seconds", 5);
        moveCancelDistance = config.getDouble("teleport.move-cancel-distance", 2.0);
        maxLocationAttempts = config.getInt("teleport.max-location-attempts", 80);
    }

    public DimensionSettings settings(RtpDimension dimension) {
        return settings.get(dimension);
    }

    public int countdownSeconds() {
        return countdownSeconds;
    }

    public double moveCancelDistance() {
        return moveCancelDistance;
    }

    public int maxLocationAttempts() {
        return maxLocationAttempts;
    }

    public void saveDimension(RtpDimension dimension) {
        DimensionSettings dimensionSettings = settings.get(dimension);
        String path = "dimensions." + dimension.key();
        FileConfiguration config = plugin.getConfig();
        config.set(path + ".enabled", dimensionSettings.enabled());
        config.set(path + ".world", dimensionSettings.worldName());
        config.set(path + ".min-x", dimensionSettings.minX());
        config.set(path + ".max-x", dimensionSettings.maxX());
        config.set(path + ".min-z", dimensionSettings.minZ());
        config.set(path + ".max-z", dimensionSettings.maxZ());
        config.set(path + ".min-y", dimensionSettings.minY());
        config.set(path + ".max-y", dimensionSettings.maxY());
        plugin.saveConfig();
    }

    /** The configured world, or the first loaded world of the dimension's environment. */
    public World world(RtpDimension dimension) {
        World world = Bukkit.getWorld(settings(dimension).worldName());
        if (world != null) {
            return world;
        }
        for (World candidate : Bukkit.getWorlds()) {
            if (candidate.getEnvironment() == dimension.environment()) {
                return candidate;
            }
        }
        return null;
    }
}
