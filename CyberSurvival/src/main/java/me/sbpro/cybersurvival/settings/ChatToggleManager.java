package me.sbpro.cybersurvival.settings;

import me.sbpro.cybersurvival.CyberSurvival;

import java.util.UUID;

/** Whether a player sees chat. Enabled by default. */
public class ChatToggleManager {

    private static final String KEY = "chat";

    private final SettingsStorage storage;

    public ChatToggleManager(CyberSurvival plugin) {
        this.storage = plugin.getSettingsStorage();
    }

    public boolean isChatDisabled(UUID uuid) {
        return !storage.isEnabled(uuid, KEY, true);
    }

    public void disableChat(UUID uuid) {
        storage.setEnabled(uuid, KEY, false);
    }

    public void enableChat(UUID uuid) {
        storage.setEnabled(uuid, KEY, true);
    }

    public void toggleChat(UUID uuid) {
        storage.setEnabled(uuid, KEY, isChatDisabled(uuid));
    }
}
