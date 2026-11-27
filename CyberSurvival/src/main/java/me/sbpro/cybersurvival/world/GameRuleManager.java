package me.sbpro.cybersurvival.world;

import me.sbpro.cybersurvival.CyberSurvival;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Forces the gamerules from config.yml (gamerules.rules) in every world not in gamerules.disabled-worlds.
 * Applied on startup, on /cybersurvival reload, and when a world loads (e.g. Multiverse worlds).
 */
public final class GameRuleManager implements Listener {

    private final CyberSurvival plugin;

    private boolean enabled;
    private final Map<GameRule<?>, Object> rules = new LinkedHashMap<>();
    private final List<String> invalidEntries = new ArrayList<>();
    private final Set<String> disabledWorlds = new HashSet<>();

    public GameRuleManager(CyberSurvival plugin) {
        this.plugin = plugin;
    }

    /** Re-reads the gamerules section from the (already reloaded) config. */
    public void load() {
        rules.clear();
        invalidEntries.clear();
        disabledWorlds.clear();

        enabled = plugin.getConfig().getBoolean("gamerules.enabled", true);

        for (String world : plugin.getConfig().getStringList("gamerules.disabled-worlds")) {
            disabledWorlds.add(world.trim().toLowerCase(Locale.ROOT));
        }

        ConfigurationSection section = plugin.getConfig().getConfigurationSection("gamerules.rules");
        if (section == null) {
            return;
        }

        for (String name : section.getKeys(false)) {
            NamespacedKey key = NamespacedKey.fromString(name.toLowerCase());
            GameRule<?> rule = key == null ? null : Registry.GAME_RULE.get(key);

            if (rule == null) {
                invalidEntries.add(name);
                plugin.getLogger().warning("Unknown gamerule in config: '" + name + "'");
                continue;
            }

            Object value = parse(rule, section.get(name));
            if (value == null) {
                invalidEntries.add(name);
                plugin.getLogger().warning("Invalid value for gamerule '" + name + "': " + section.get(name)
                        + " (expected " + rule.getType().getSimpleName() + ")");
                continue;
            }

            rules.put(rule, value);
        }
    }

    /** Applies the rules to every loaded world. Returns the number of worlds updated. */
    public int applyAll() {
        if (!enabled) {
            return 0;
        }

        int count = 0;
        for (World world : Bukkit.getWorlds()) {
            if (isDisabledIn(world)) {
                continue;
            }
            apply(world);
            count++;
        }
        return count;
    }

    // Covers worlds loaded after startup (Multiverse, /mv create, etc.)
    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        if (enabled && !isDisabledIn(event.getWorld())) {
            apply(event.getWorld());
        }
    }

    // Matches the world name ("SurvivalSpawn") or its key ("minecraft:the_end")
    private boolean isDisabledIn(World world) {
        return disabledWorlds.contains(world.getName().toLowerCase(Locale.ROOT))
                || disabledWorlds.contains(world.getKey().toString());
    }

    private void apply(World world) {
        for (Map.Entry<GameRule<?>, Object> entry : rules.entrySet()) {
            set(world, entry.getKey(), entry.getValue());
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> void set(World world, GameRule<T> rule, Object value) {
        world.setGameRule(rule, (T) value);
    }

    // Converts the YAML value to the gamerule's type, or null if it doesn't fit.
    private static Object parse(GameRule<?> rule, Object raw) {
        if (raw == null) {
            return null;
        }

        if (rule.getType() == Boolean.class) {
            if (raw instanceof Boolean bool) {
                return bool;
            }
            String text = raw.toString();
            if (text.equalsIgnoreCase("true") || text.equalsIgnoreCase("false")) {
                return Boolean.parseBoolean(text);
            }
            return null;
        }

        if (rule.getType() == Integer.class) {
            if (raw instanceof Number number) {
                return number.intValue();
            }
            try {
                return Integer.parseInt(raw.toString().trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }

        return null;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public List<String> getInvalidEntries() {
        return List.copyOf(invalidEntries);
    }
}
