package me.sbpro.cybersurvival.settings;

import me.sbpro.cyberprofiles.CyberProfiles;
import me.sbpro.cyberprofiles.friends.FriendSettingsManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The only class that touches CyberProfiles, so /settings still loads when it isn't installed.
 * Friend settings are stored by CyberProfiles (the same toggles are in /friends -> Settings).
 */
final class FriendSettingsBridge {

    /** One toggle button: its text, tooltip and what clicking it does. */
    record FriendToggle(Component label, Component description, Consumer<Player> toggle) {
    }

    private FriendSettingsBridge() {
    }

    static boolean isAvailable() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("CyberProfiles");
        return plugin != null && plugin.isEnabled();
    }

    static List<FriendToggle> toggles(Player player) {

        List<FriendToggle> toggles = new ArrayList<>();

        if (!(Bukkit.getPluginManager().getPlugin("CyberProfiles") instanceof CyberProfiles profiles)
                || profiles.getFriendSettings() == null) {
            return toggles;
        }

        FriendSettingsManager settings = profiles.getFriendSettings();

        for (FriendSettingsManager.FriendSetting setting : FriendSettingsManager.FriendSetting.values()) {
            boolean enabled = settings.isEnabled(player.getUniqueId(), setting);
            toggles.add(new FriendToggle(
                    Component.text(setting.label() + ": ", NamedTextColor.WHITE)
                            .append(me.sbpro.cyberprofiles.Messages.friendSettingState(enabled)),
                    Component.text(setting.description(), NamedTextColor.WHITE),
                    clicked -> clicked.sendMessage(me.sbpro.cyberprofiles.Messages.friendSettingToggled(
                            setting.label(), settings.toggle(clicked.getUniqueId(), setting)))
            ));
        }

        return toggles;
    }
}
