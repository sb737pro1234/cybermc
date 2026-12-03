package me.sbpro.cyberstaff.anticheat;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** anticheat.yml: which checks run, and the few numbers worth tuning. */
public final class AnticheatConfig {

    /** One xray ore (e.g. "diamond") with the blocks that count and when it flags. */
    public record OreGroup(String name, int minHiddenVeins, int maxStonePerVein) {
    }

    private final JavaPlugin plugin;
    private YamlConfiguration config;

    private final Set<CheckType> enabled = EnumSet.noneOf(CheckType.class);
    private final Map<Material, OreGroup> xrayOres = new EnumMap<>(Material.class);
    private final Map<String, OreGroup> xrayGroups = new java.util.HashMap<>();

    public AnticheatConfig(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "anticheat.yml");
        if (!file.exists()) {
            plugin.saveResource("anticheat.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(file);

        // Anything missing from the server's file (e.g. after an update) uses the built-in values.
        YamlConfiguration defaults = defaults();
        config.setDefaults(defaults);

        enabled.clear();
        if (config.getBoolean("enabled", true)) {
            for (CheckType check : CheckType.values()) {
                if (config.getBoolean("checks." + check.id(), true)) {
                    enabled.add(check);
                }
            }
        }

        // Older files had "ores" as a plain list of diamond/debris; use the built-in groups then.
        ConfigurationSection ores = config.isConfigurationSection("xray.ores")
                ? config.getConfigurationSection("xray.ores")
                : defaults.getConfigurationSection("xray.ores");

        xrayOres.clear();
        xrayGroups.clear();
        if (ores != null) {
            for (String name : ores.getKeys(false)) {
                ConfigurationSection section = ores.getConfigurationSection(name);
                if (section == null) {
                    continue;
                }
                OreGroup group = new OreGroup(name,
                        Math.max(1, section.getInt("min-hidden-veins", 4)),
                        Math.max(1, section.getInt("max-stone-per-vein", 60)));
                xrayGroups.put(name, group);
                for (String block : section.getStringList("blocks")) {
                    Material material = Material.matchMaterial(block.toUpperCase(Locale.ROOT));
                    if (material != null) {
                        xrayOres.put(material, group);
                    } else {
                        plugin.getLogger().warning("anticheat.yml: unknown xray block '" + block + "' in " + name);
                    }
                }
            }
        }
    }

    private YamlConfiguration defaults() {
        InputStream stream = plugin.getResource("anticheat.yml");
        if (stream == null) {
            return new YamlConfiguration();
        }
        return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }

    public boolean isEnabled(CheckType check) {
        return enabled.contains(check);
    }

    public int flagCooldownSeconds() {
        return config.getInt("flag-cooldown-seconds", 3);
    }

    public boolean alerts() {
        return config.getBoolean("alerts", true);
    }

    public double minTps() {
        return config.getDouble("min-tps", 18.0);
    }

    // ---------------------------------------------------------------- combat

    public double reachLeeway() {
        return config.getDouble("reach.leeway", 0.4);
    }

    public int maxCps() {
        return config.getInt("autoclicker.max-cps", 20);
    }

    // ---------------------------------------------------------------- world

    public int maxPlacesPerSecond() {
        return config.getInt("fast-place.max-per-second", 15);
    }

    // ---------------------------------------------------------------- xray

    /** The xray group this block belongs to, or null if it isn't an ore we track. */
    public OreGroup xrayGroup(Material material) {
        return xrayOres.get(material);
    }

    /** The xray group with this name (e.g. "diamond"), or null. */
    public OreGroup xrayGroup(String name) {
        return xrayGroups.get(name);
    }

    public int xrayWindowMinutes() {
        return config.getInt("xray.window-minutes", 30);
    }
}
