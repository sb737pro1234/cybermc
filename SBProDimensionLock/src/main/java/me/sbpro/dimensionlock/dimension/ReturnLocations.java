package me.sbpro.dimensionlock.dimension;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import me.sbpro.dimensionlock.SBProDimensionLock;

/**
 * Where each player was just before they last entered each dimension, so a locked dimension can send
 * them back there. Saved in returns.yml (world stored by name so unloaded worlds don't break loading).
 */
public final class ReturnLocations {

    private record Saved(String world, double x, double y, double z, float yaw, float pitch) {

        Location toLocation() {
            World loaded = Bukkit.getWorld(world);
            return loaded == null ? null : new Location(loaded, x, y, z, yaw, pitch);
        }
    }

    private final SBProDimensionLock plugin;
    private final File file;
    private final Map<UUID, Map<Dimension, Saved>> saved = new HashMap<>();
    private boolean dirty = false;

    public ReturnLocations(SBProDimensionLock plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "returns.yml");
        load();
    }

    private void load() {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);

        for (String key : yaml.getKeys(false)) {
            ConfigurationSection player = yaml.getConfigurationSection(key);
            if (player == null) continue;

            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }

            for (String dimensionId : player.getKeys(false)) {
                Dimension dimension = Dimension.parse(dimensionId);
                ConfigurationSection s = player.getConfigurationSection(dimensionId);
                if (dimension == null || s == null || s.getString("world") == null) continue;

                saved.computeIfAbsent(uuid, u -> new EnumMap<>(Dimension.class)).put(dimension, new Saved(
                        s.getString("world"), s.getDouble("x"), s.getDouble("y"), s.getDouble("z"),
                        (float) s.getDouble("yaw"), (float) s.getDouble("pitch")));
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();

        saved.forEach((uuid, byDimension) -> byDimension.forEach((dimension, s) -> {
            String path = uuid + "." + dimension.id() + ".";
            yaml.set(path + "world", s.world());
            yaml.set(path + "x", s.x());
            yaml.set(path + "y", s.y());
            yaml.set(path + "z", s.z());
            yaml.set(path + "yaw", s.yaw());
            yaml.set(path + "pitch", s.pitch());
        }));

        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
            dirty = false;
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save returns.yml: " + e.getMessage());
        }
    }

    public void saveIfDirty() {
        if (dirty) save();
    }

    /** Remembers where the player was right before entering this dimension. */
    public void record(Player player, Dimension entering, Location from) {
        if (entering == null || from.getWorld() == null) return;

        saved.computeIfAbsent(player.getUniqueId(), u -> new EnumMap<>(Dimension.class)).put(entering, new Saved(
                from.getWorld().getName(), from.getX(), from.getY(), from.getZ(), from.getYaw(), from.getPitch()));
        dirty = true;
    }

    /** Where they were before entering this dimension, or null if unknown / world not loaded. */
    public Location get(Player player, Dimension dimension) {
        Map<Dimension, Saved> byDimension = saved.get(player.getUniqueId());
        Saved s = byDimension == null ? null : byDimension.get(dimension);
        return s == null ? null : s.toLocation();
    }
}
