package me.sbpro.cybersurvival.settings;

import me.sbpro.cybersurvival.CyberSurvival;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Whether a player glows. Disabled by default. */
public class GlowManager {

    private static final String KEY = "glow";

    private final SettingsStorage storage;

    public GlowManager(CyberSurvival plugin) {
        this.storage = plugin.getSettingsStorage();
    }

    public boolean isGlowEnabled(UUID uuid) {
        return storage.isEnabled(uuid, KEY, false);
    }

    public void enableGlow(Player player) {
        player.setGlowing(true);
        storage.setEnabled(player.getUniqueId(), KEY, true);
    }

    public void disableGlow(Player player) {
        player.setGlowing(false);
        storage.setEnabled(player.getUniqueId(), KEY, false);
    }

    public void toggleGlow(Player player) {
        if (isGlowEnabled(player.getUniqueId())) {
            disableGlow(player);
        } else {
            enableGlow(player);
        }
    }
}
