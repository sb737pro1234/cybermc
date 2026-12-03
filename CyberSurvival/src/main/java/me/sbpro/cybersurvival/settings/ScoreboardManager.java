package me.sbpro.cybersurvival.settings;

import me.sbpro.cybersurvival.CyberSurvival;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Each player's scoreboard on/off choice (/settings). The sidebar itself is drawn by the tab package. Enabled by default. */
public class ScoreboardManager {

    private static final String KEY = "scoreboard";

    private final CyberSurvival plugin;
    private final SettingsStorage storage;

    public ScoreboardManager(CyberSurvival plugin) {
        this.plugin = plugin;
        this.storage = plugin.getSettingsStorage();
    }

    public boolean isScoreboardEnabled(UUID uuid) {
        return storage.isEnabled(uuid, KEY, true);
    }

    public void enableScoreboard(Player player) {
        storage.setEnabled(player.getUniqueId(), KEY, true);
        refresh();
    }

    public void disableScoreboard(Player player) {
        storage.setEnabled(player.getUniqueId(), KEY, false);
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
}
