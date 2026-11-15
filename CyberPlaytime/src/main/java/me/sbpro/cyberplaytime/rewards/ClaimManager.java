package me.sbpro.cyberplaytime.rewards;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

/** Stores which milestones each player has claimed, in claimed.yml (players.&lt;uuid&gt;: [milestone ids]). */
public final class ClaimManager {

    private final Plugin plugin;
    private final File file;
    private final Map<UUID, Set<String>> claimed = new HashMap<>();

    public ClaimManager(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "claimed.yml");
        load();
    }

    public boolean hasClaimed(UUID player, Milestone milestone) {
        return claimed.getOrDefault(player, Set.of()).contains(milestone.id());
    }

    public int claimedCount(UUID player) {
        return claimed.getOrDefault(player, Set.of()).size();
    }

    /** Marks the milestone as claimed and saves straight away. */
    public void markClaimed(UUID player, Milestone milestone) {
        claimed.computeIfAbsent(player, uuid -> new HashSet<>()).add(milestone.id());
        save();
    }

    /** Makes the milestone (or every milestone if null) claimable again. */
    public void reset(UUID player, Milestone milestone) {
        Set<String> ids = claimed.get(player);
        if (ids == null) return;

        if (milestone != null) ids.remove(milestone.id());
        else ids.clear();

        if (ids.isEmpty()) claimed.remove(player);
        save();
    }

    public void load() {
        claimed.clear();
        if (!file.exists()) return;

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = yaml.getConfigurationSection("players");
        if (players == null) return;

        for (String raw : players.getKeys(false)) {
            try {
                claimed.put(UUID.fromString(raw), new HashSet<>(players.getStringList(raw)));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipping invalid UUID in claimed.yml: " + raw);
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        claimed.forEach((uuid, ids) -> yaml.set("players." + uuid, ids.stream().sorted().toList()));

        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save claimed.yml: " + e.getMessage());
        }
    }
}
