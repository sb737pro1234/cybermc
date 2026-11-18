package me.sbpro.cyberrewards.dailylogin;

import java.io.File;
import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

/**
 * The calendar's state, in dailylogin.yml: which day the server is on, the date it last moved on,
 * and which days of the current cycle each player has claimed.
 * <p>
 * The day moves on at midnight in the configured timezone. Days that pass while the server is
 * offline still count, so the calendar always keeps pace with real time.
 */
public final class DailyLoginManager {

    private final Plugin plugin;
    private final DailyRewardManager rewards;
    private final File file;
    private final Map<UUID, Set<Integer>> claimed = new HashMap<>();

    private ZoneId zone = ZoneId.of("UTC");
    private int currentDay = 1;
    private LocalDate lastReset;

    public DailyLoginManager(Plugin plugin, DailyRewardManager rewards) {
        this.plugin = plugin;
        this.rewards = rewards;
        this.file = new File(plugin.getDataFolder(), "dailylogin.yml");
        loadZone();
        load();
    }

    public void loadZone() {
        String raw = plugin.getConfig().getString("Timezone", "UTC");
        try {
            zone = ZoneId.of(raw);
        } catch (DateTimeException e) {
            plugin.getLogger().warning("Invalid Timezone '" + raw + "' in config.yml; using UTC.");
            zone = ZoneId.of("UTC");
        }
    }

    public LocalDate today() {
        return LocalDate.now(zone);
    }

    public int currentDay() {
        return currentDay;
    }

    public boolean hasClaimed(UUID player, int day) {
        return claimed.getOrDefault(player, Set.of()).contains(day);
    }

    public boolean hasClaimedToday(UUID player) {
        return hasClaimed(player, currentDay);
    }

    /** Marks today's reward as claimed and saves straight away. */
    public void markClaimedToday(UUID player) {
        claimed.computeIfAbsent(player, uuid -> new TreeSet<>()).add(currentDay);
        save();
    }

    /**
     * Moves the calendar on if midnight has passed since the last reset.
     *
     * @return true if the day changed
     */
    public boolean checkRollover() {
        LocalDate today = today();
        if (lastReset == null) {
            lastReset = today;
            save();
            return false;
        }

        long passed = ChronoUnit.DAYS.between(lastReset, today);
        if (passed <= 0) return false;

        int days = Math.max(1, rewards.dayCount());
        long next = currentDay + passed;

        // Looped past the last day: a new cycle starts, so everyone's claims are cleared
        if (next > days) claimed.clear();

        currentDay = (int) ((next - 1) % days) + 1;
        lastReset = today;
        save();
        return true;
    }

    /**
     * Sets the current day (the next one starts at midnight). Claims for this day and later
     * are cleared, since those days haven't happened yet in the new position.
     */
    public void setDay(int day) {
        currentDay = day;
        lastReset = today();

        claimed.values().forEach(days -> days.removeIf(claimedDay -> claimedDay >= day));
        claimed.values().removeIf(Set::isEmpty);
        save();
    }

    /** Keeps the current day inside the calendar if rewards.yml was shortened. */
    public void clampDay() {
        int days = rewards.dayCount();
        if (days > 0 && currentDay > days) {
            plugin.getLogger().warning("Current day " + currentDay + " is past the last day (" + days + "); moving to day 1.");
            setDay(1);
        }
    }

    public void load() {
        claimed.clear();
        if (!file.exists()) return;

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        currentDay = Math.max(1, yaml.getInt("Current Day", 1));

        String reset = yaml.getString("Last Reset");
        try {
            lastReset = reset == null ? null : LocalDate.parse(reset);
        } catch (DateTimeParseException e) {
            plugin.getLogger().warning("Invalid Last Reset in dailylogin.yml: " + reset);
            lastReset = null;
        }

        ConfigurationSection players = yaml.getConfigurationSection("Claimed");
        if (players == null) return;

        for (String raw : players.getKeys(false)) {
            try {
                claimed.put(UUID.fromString(raw), new TreeSet<>(players.getIntegerList(raw)));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipping invalid UUID in dailylogin.yml: " + raw);
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("Current Day", currentDay);
        yaml.set("Last Reset", lastReset == null ? null : lastReset.toString());
        claimed.forEach((uuid, days) -> yaml.set("Claimed." + uuid, days.stream().sorted().toList()));

        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save dailylogin.yml: " + e.getMessage());
        }
    }
}
