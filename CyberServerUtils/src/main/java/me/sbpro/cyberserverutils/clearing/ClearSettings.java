package me.sbpro.cyberserverutils.clearing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/** The entity-clearing section of config.yml, read once per (re)load. */
public record ClearSettings(
        boolean enabled,
        int interval,
        boolean adaptive,
        Metric metric,
        List<Tier> tiers,
        boolean gate,
        double msptThreshold,
        int sustainedSeconds,
        Protection protect,
        Set<String> worlds,
        Set<String> whitelist,
        Set<String> itemWhitelist,
        Set<Integer> chatWarnings,
        Set<Integer> actionBarWarnings,
        int countdownFrom,
        int dropLock,
        int freeze,
        boolean sound,
        boolean console
) {

    public enum Metric { ENTITY_COUNT, PLAYER_COUNT }

    public record Tier(int threshold, int interval) {}

    public record Protection(
            boolean named,
            boolean tamed,
            boolean armored,
            boolean allMobs,
            boolean mobsInBoats,
            boolean bredMobs,
            boolean playerHeads,
            boolean showcases,
            boolean pets,
            boolean npcs,
            boolean mythicMobs,
            Set<String> tags
    ) {}

    public static ClearSettings load(FileConfiguration config, Logger logger) {
        String path = "entity-clearing.";

        int interval = config.getInt(path + "interval", 1800);
        if (interval <= 0) {
            logger.warning("entity-clearing.interval must be above 0, using 1800.");
            interval = 1800;
        }

        Metric metric;
        try {
            metric = Metric.valueOf(config.getString(path + "adaptive-interval.metric", "ENTITY_COUNT").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            logger.warning("Unknown entity-clearing.adaptive-interval.metric, using ENTITY_COUNT.");
            metric = Metric.ENTITY_COUNT;
        }

        // Highest threshold first, so the first match is the one that wins
        List<Tier> tiers = new ArrayList<>();
        for (Map<?, ?> map : config.getMapList(path + "adaptive-interval.tiers")) {
            if (map.get("threshold") instanceof Number threshold && map.get("interval") instanceof Number tierInterval
                    && tierInterval.intValue() > 0) {
                tiers.add(new Tier(threshold.intValue(), tierInterval.intValue()));
            } else {
                logger.warning("Skipped an invalid adaptive-interval tier: " + map);
            }
        }
        tiers.sort(Comparator.comparingInt(Tier::threshold).reversed());

        String protect = path + "protect.";
        Protection protection = new Protection(
                config.getBoolean(protect + "named", true),
                config.getBoolean(protect + "tamed", true),
                config.getBoolean(protect + "armored", false),
                config.getBoolean(protect + "all-mobs", false),
                config.getBoolean(protect + "mobs-in-boats", true),
                config.getBoolean(protect + "bred-mobs", true),
                config.getBoolean(protect + "player-heads", true),
                config.getBoolean(protect + "showcases", true),
                config.getBoolean(protect + "pets", true),
                config.getBoolean(protect + "npcs", true),
                config.getBoolean(protect + "mythic-mobs", false),
                clean(config.getStringList(protect + "tags"), false)
        );

        return new ClearSettings(
                config.getBoolean("modules.entity-clearing", true),
                interval,
                config.getBoolean(path + "adaptive-interval.enabled", false),
                metric,
                List.copyOf(tiers),
                config.getBoolean(path + "performance-gate.enabled", false),
                config.getDouble(path + "performance-gate.mspt-threshold", 45.0),
                Math.max(0, config.getInt(path + "performance-gate.sustained-seconds", 300)),
                protection,
                clean(config.getStringList(path + "worlds"), false),
                clean(config.getStringList(path + "whitelist"), true),
                clean(config.getStringList(path + "item-whitelist"), true),
                Set.copyOf(config.getIntegerList(path + "chat-warnings")),
                Set.copyOf(config.getIntegerList(path + "action-bar-warnings")),
                Math.max(0, config.getInt(path + "countdown-from", 15)),
                Math.max(0, config.getInt(path + "drop-lock", 15)),
                Math.max(0, config.getInt(path + "freeze", 3)),
                config.getBoolean(path + "sound", true),
                config.getBoolean(path + "console", false)
        );
    }

    /** The interval for this metric value, or the base interval if no tier matches. */
    public int intervalFor(int metricValue) {
        if (metricValue >= 0) {
            for (Tier tier : tiers) {
                if (metricValue >= tier.threshold()) {
                    return tier.interval();
                }
            }
        }
        return interval;
    }

    private static Set<String> clean(List<String> values, boolean upperCase) {
        Set<String> cleaned = new HashSet<>();
        for (String value : values) {
            String trimmed = value.trim();
            if (!trimmed.isEmpty()) {
                cleaned.add(upperCase ? trimmed.toUpperCase(Locale.ROOT) : trimmed);
            }
        }
        return Set.copyOf(cleaned);
    }
}
