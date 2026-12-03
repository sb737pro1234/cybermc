package me.sbpro.cybersurvival.settings;

import me.sbpro.cybersurvival.CyberSurvival;

import java.util.UUID;

/** Whether the "CyberMC / Welcome to CyberMC" title is shown on join. Enabled by default. */
public class JoinTitleManager {

    private static final String KEY = "jointitle";

    private final SettingsStorage storage;

    public JoinTitleManager(CyberSurvival plugin) {
        this.storage = plugin.getSettingsStorage();
    }

    public boolean isJoinTitleEnabled(UUID uuid) {
        return storage.isEnabled(uuid, KEY, true);
    }

    public void toggleJoinTitle(UUID uuid) {
        storage.setEnabled(uuid, KEY, !isJoinTitleEnabled(uuid));
    }
}
