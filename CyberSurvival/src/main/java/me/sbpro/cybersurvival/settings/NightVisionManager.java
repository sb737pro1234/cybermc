package me.sbpro.cybersurvival.settings;

import me.sbpro.cybersurvival.CyberSurvival;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.UUID;

/** Permanent night vision. Disabled by default. */
public class NightVisionManager {

    private static final String KEY = "nightvision";

    private final SettingsStorage storage;

    public NightVisionManager(CyberSurvival plugin) {
        this.storage = plugin.getSettingsStorage();
    }

    public boolean isNightVisionEnabled(UUID uuid) {
        return storage.isEnabled(uuid, KEY, false);
    }

    public void enableNightVision(Player player) {
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.NIGHT_VISION, PotionEffect.INFINITE_DURATION, 0, false, false));
        storage.setEnabled(player.getUniqueId(), KEY, true);
    }

    public void disableNightVision(Player player) {
        player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        storage.setEnabled(player.getUniqueId(), KEY, false);
    }

    public void toggleNightVision(Player player) {
        if (isNightVisionEnabled(player.getUniqueId())) {
            disableNightVision(player);
        } else {
            enableNightVision(player);
        }
    }
}
