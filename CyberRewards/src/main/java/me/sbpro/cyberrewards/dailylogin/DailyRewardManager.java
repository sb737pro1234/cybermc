package me.sbpro.cyberrewards.dailylogin;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

/** Loads the calendar's rewards from rewards.yml (Rewards.Days.&lt;day&gt;). */
public final class DailyRewardManager {

    /** The menu fits 4 weeks (7 per row). */
    public static final int MAX_DAYS = DailyLoginMenuHolder.MAX_DAYS;

    private static final String DAYS_PATH = "Rewards.Days";

    private final Plugin plugin;
    private final File file;
    private final TreeMap<Integer, DailyReward> rewards = new TreeMap<>();

    public DailyRewardManager(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "rewards.yml");
        load();
    }

    public void load() {
        if (!file.exists()) plugin.saveResource("rewards.yml", false);

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        rewards.clear();

        ConfigurationSection days = yaml.getConfigurationSection(DAYS_PATH);
        if (days == null) {
            plugin.getLogger().warning("rewards.yml has no Rewards.Days section; the daily login calendar is empty.");
            return;
        }

        for (String key : days.getKeys(false)) {
            int day;
            try {
                day = Integer.parseInt(key);
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Skipping invalid day in rewards.yml: " + key);
                continue;
            }
            if (day < 1 || day > MAX_DAYS) {
                plugin.getLogger().warning("Skipping day " + day + " in rewards.yml (days must be 1-" + MAX_DAYS + ").");
                continue;
            }

            ConfigurationSection section = days.getConfigurationSection(key);
            if (section == null) continue;

            List<String> commands = section.isList("Command")
                    ? section.getStringList("Command")
                    : section.getString("Command") == null ? List.of() : List.of(section.getString("Command"));

            rewards.put(day, new DailyReward(day, section.getString("Display Name"), List.copyOf(commands)));
        }

        for (int day = 1; day <= dayCount(); day++) {
            if (!rewards.containsKey(day)) {
                plugin.getLogger().warning("Day " + day + " is missing from rewards.yml; it will give nothing.");
            }
        }
    }

    /** Number of days in the calendar: the highest day listed. */
    public int dayCount() {
        return rewards.isEmpty() ? 0 : rewards.lastKey();
    }

    /** The reward for a day, or an empty one if the day is a gap in rewards.yml. */
    public DailyReward get(int day) {
        DailyReward reward = rewards.get(day);
        return reward != null ? reward : new DailyReward(day, null, List.of());
    }

    public List<DailyReward> all() {
        List<DailyReward> all = new ArrayList<>();
        for (int day = 1; day <= dayCount(); day++) all.add(get(day));
        return all;
    }
}
