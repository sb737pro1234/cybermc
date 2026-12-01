package me.sbpro.cybersurvival.settings;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Entity clear and reboot notification toggles. CyberServerUtils reads them from the player's data
 * (key present = turned off), so this needs no dependency on it; the buttons only show while it's running.
 */
final class ClearLagSettingsBridge {

    static final NamespacedKey CHAT_OFF = NamespacedKey.fromString("cyberserverutils:clear_chat_off");
    static final NamespacedKey ACTION_BAR_OFF = NamespacedKey.fromString("cyberserverutils:clear_actionbar_off");
    static final NamespacedKey REBOOT_CHAT_OFF = NamespacedKey.fromString("cyberserverutils:reboot_chat_off");

    private ClearLagSettingsBridge() {
    }

    static boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("CyberServerUtils");
    }

    static boolean isEnabled(Player player, NamespacedKey offKey) {
        return !player.getPersistentDataContainer().has(offKey);
    }

    static void toggle(Player player, NamespacedKey offKey) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        if (data.has(offKey)) {
            data.remove(offKey);
        } else {
            data.set(offKey, PersistentDataType.BYTE, (byte) 1);
        }
    }
}
