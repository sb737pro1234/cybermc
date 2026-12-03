package me.sbpro.cybersurvival.tab;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** tab.yml, read once per (re)load. */
public record TabConfig(
        List<String> header,
        List<String> footer,
        String sortBy,
        boolean layoutEnabled,
        List<Group> groups,
        boolean scoreboardEnabled,
        String scoreboardTitle,
        List<String> scoreboardLines
) {

    /** Three columns of 20. */
    public static final int SLOTS = 60;
    public static final int MAX_LINES = 15;

    /**
     * A layout group: players with {@code permission} (null = anyone) fill slots {@code first}..{@code last} (0-based).
     */
    public record Group(String name, String permission, int first, int last) {}

    public static TabConfig load(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "tab.yml");
        if (!file.exists()) {
            plugin.saveResource("tab.yml", false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        Logger logger = plugin.getLogger();

        List<Group> groups = new ArrayList<>();
        ConfigurationSection section = yaml.getConfigurationSection("tab.layout.groups");
        if (section != null) {
            for (String name : section.getKeys(false)) {
                String permission = section.getString(name + ".permission");
                String slots = section.getString(name + ".slots", "");
                int[] range = parseRange(slots);
                if (range == null) {
                    logger.warning("tab.yml: layout group '" + name + "' has invalid slots '" + slots
                            + "' (use something like 1-20, between 1 and " + SLOTS + ").");
                    continue;
                }
                groups.add(new Group(name, permission == null || permission.isBlank() ? null : permission,
                        range[0], range[1]));
            }
        }

        List<String> lines = yaml.getStringList("scoreboard.lines");
        if (lines.size() > MAX_LINES) {
            logger.warning("tab.yml: the scoreboard can only show " + MAX_LINES + " lines, the rest are ignored.");
            lines = lines.subList(0, MAX_LINES);
        }

        return new TabConfig(
                yaml.getStringList("tab.header"),
                yaml.getStringList("tab.footer"),
                yaml.getString("tab.sort-by", ""),
                yaml.getBoolean("tab.layout.enabled", true),
                List.copyOf(groups),
                yaml.getBoolean("scoreboard.enabled", true),
                yaml.getString("scoreboard.title", ""),
                List.copyOf(lines)
        );
    }

    /** "1-20" or "5" -> 0-based {first, last}, or null when invalid. */
    private static int[] parseRange(String text) {
        try {
            String[] parts = text.trim().split("\\s*-\\s*");
            int first = Integer.parseInt(parts[0]);
            int last = parts.length > 1 ? Integer.parseInt(parts[1]) : first;
            if (parts.length > 2 || first < 1 || last > SLOTS || first > last) return null;
            return new int[]{first - 1, last - 1};
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
