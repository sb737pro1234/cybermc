package me.sbpro.cyberserverutils.clearing;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

import org.bukkit.configuration.file.FileConfiguration;

/** The entity-clearing section of config.yml, read once per (re)load. */
public record ClearSettings(
        boolean enabled,
        int interval,
        Protection protect,
        Set<String> worlds,
        Set<String> whitelist,
        Set<String> itemWhitelist,
        int dropLock,
        int freeze,
        boolean sound,
        boolean console
) {

    // Warning times are fixed: chat at 60s and 15s, action bar at 60s and 30s, then a live action bar countdown from 15s
    public static final Set<Integer> CHAT_WARNINGS = Set.of(60, 15);
    public static final Set<Integer> ACTION_BAR_WARNINGS = Set.of(60, 30);
    public static final int COUNTDOWN_FROM = 15;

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

        int interval = config.getInt(path + "interval", 900);
        if (interval <= 0) {
            logger.warning("entity-clearing.interval must be above 0, using 900.");
            interval = 900;
        }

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
                config.getBoolean(path + "enabled", true),
                interval,
                protection,
                clean(config.getStringList(path + "worlds"), false),
                clean(config.getStringList(path + "whitelist"), true),
                clean(config.getStringList(path + "item-whitelist"), true),
                Math.max(0, config.getInt(path + "drop-lock", 15)),
                Math.max(0, config.getInt(path + "freeze", 3)),
                config.getBoolean(path + "sound", true),
                config.getBoolean(path + "console", false)
        );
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
