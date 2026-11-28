package me.sbpro.cyberprofiles.friends;

import me.sbpro.cyberprofiles.CyberProfiles;
import me.sbpro.cyberprofiles.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.metadata.MetadataValue;

import java.util.UUID;
import java.util.function.Function;

/**
 * Friend notifications: "Friend X joined / left / died." Sent to online friends who have
 * Friend Notifications on, and never about a vanished player (CyberStaff's "vanished" flag).
 */
public final class FriendsListener implements Listener {

    private final CyberProfiles plugin;
    private final FriendManager friendManager;
    private final FriendSettingsManager settings;

    public FriendsListener(CyberProfiles plugin, FriendManager friendManager, FriendSettingsManager settings) {
        this.plugin = plugin;
        this.friendManager = friendManager;
        this.settings = settings;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player joined = event.getPlayer();
        // Next tick, so vanish (applied on join) is already in place.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (joined.isOnline()) {
                notifyFriends(joined, Messages::friendJoined);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        notifyFriends(event.getPlayer(), Messages::friendLeft);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        notifyFriends(event.getPlayer(), Messages::friendDied);
    }

    private void notifyFriends(Player subject, Function<String, Component> message) {

        if (isVanished(subject)) {
            return;
        }

        Component text = message.apply(subject.getName());

        for (UUID uuid : friendManager.getFriends(subject.getUniqueId())) {

            Player friend = Bukkit.getPlayer(uuid);

            if (friend == null || friend.equals(subject) || !friend.canSee(subject)) {
                continue;
            }

            if (!settings.isEnabled(uuid, FriendSettingsManager.FriendSetting.NOTIFICATIONS)) {
                continue;
            }

            friend.sendMessage(text);
        }
    }

    private static boolean isVanished(Player player) {
        for (MetadataValue value : player.getMetadata("vanished")) {
            if (value.asBoolean()) {
                return true;
            }
        }
        return false;
    }
}
