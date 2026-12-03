package me.sbpro.cybersurvival.settings;

import me.sbpro.cybersurvival.CyberSurvival;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/** Each player's scoreboard on/off choice (/settings). The sidebar itself is drawn by the tab package. */
public class ScoreboardManager {

    private final CyberSurvival plugin;

    private final File file;
    private final FileConfiguration config;

    public ScoreboardManager(CyberSurvival plugin) {
        this.plugin = plugin;

        file = plugin.getSettingsStorage().getFile();
        config = plugin.getSettingsStorage().getConfig();
    }

    public boolean isScoreboardEnabled(UUID uuid) {

        String path = "players." + uuid + ".scoreboard";

        if (!config.contains(path)) {
            config.set(path, "enabled");
            save();
            return true;
        }

        return config.getString(path).equalsIgnoreCase("enabled");
    }

    public void enableScoreboard(Player player) {
        config.set("players." + player.getUniqueId() + ".scoreboard", "enabled");
        save();
        refresh();
    }

    public void disableScoreboard(Player player) {
        config.set("players." + player.getUniqueId() + ".scoreboard", "disabled");
        save();
        refresh();
    }

    public void toggleScoreboard(Player player) {

        if (isScoreboardEnabled(player.getUniqueId())) {
            disableScoreboard(player);
        } else {
            enableScoreboard(player);
        }

    }

    private void refresh() {
        if (plugin.getTabManager() != null) {
            plugin.getTabManager().refreshSoon();
        }
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
