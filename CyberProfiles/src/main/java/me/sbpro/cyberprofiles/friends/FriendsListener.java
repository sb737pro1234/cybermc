package me.sbpro.cyberprofiles.friends;

import me.sbpro.cyberprofiles.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

public final class FriendsListener implements Listener {

    private final FriendManager friendManager;
    private final FriendSettingsManager settings;

    public FriendsListener(FriendManager friendManager, FriendSettingsManager settings) {
        this.friendManager = friendManager;
        this.settings = settings;
    }

    // Tells every online friend (who has join messages on) that the player joined.
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {

        Player joined = event.getPlayer();

        for (UUID uuid : friendManager.getFriends(joined.getUniqueId())) {

            Player friend = Bukkit.getPlayer(uuid);

            if (friend == null || friend.equals(joined)) {
                continue;
            }

            if (!settings.isEnabled(uuid, FriendSettingsManager.FriendSetting.JOIN_MESSAGES)) {
                continue;
            }

            friend.sendMessage(Messages.friendJoined(joined.getName()));
        }
    }
}
