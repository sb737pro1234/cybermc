package me.sbpro.cyberprofiles.friends;

import me.sbpro.cyberprofiles.Messages;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * The friend actions themselves (with their chat messages), shared by /friends and the menus.
 * Each returns true if something changed.
 */
public final class FriendActions {

    private final FriendManager friendManager;
    private final FriendSettingsManager settings;

    public FriendActions(FriendManager friendManager, FriendSettingsManager settings) {
        this.friendManager = friendManager;
        this.settings = settings;
    }

    public FriendManager manager() {
        return friendManager;
    }

    public FriendSettingsManager settings() {
        return settings;
    }

    /** Whether target currently takes friend requests from player (always true if they already asked player). */
    public boolean acceptsRequestsFrom(Player player, Player target) {
        return settings.isEnabled(target.getUniqueId(), FriendSettingsManager.FriendSetting.REQUESTS)
                || friendManager.hasRequest(target.getUniqueId(), player.getUniqueId());
    }

    public boolean sendRequest(Player player, Player target) {

        if (target.equals(player)) {
            player.sendMessage(Messages.FRIENDS_CANNOT_ADD_SELF);
            return false;
        }

        if (friendManager.areFriends(player.getUniqueId(), target.getUniqueId())) {
            player.sendMessage(Messages.friendsAlreadyFriends(target.getName()));
            return false;
        }

        // They already asked us: just accept theirs.
        if (friendManager.hasRequest(target.getUniqueId(), player.getUniqueId())) {
            return accept(player, target);
        }

        if (!settings.isEnabled(target.getUniqueId(), FriendSettingsManager.FriendSetting.REQUESTS)) {
            player.sendMessage(Messages.friendsRequestsDisabled(target.getName()));
            return false;
        }

        if (friendManager.hasRequest(player.getUniqueId(), target.getUniqueId())) {
            player.sendMessage(Messages.friendsRequestAlreadySent(target.getName()));
            return false;
        }

        friendManager.addRequest(player.getUniqueId(), target.getUniqueId());

        player.sendMessage(Messages.friendsRequestSent(target.getName()));
        target.sendMessage(Messages.friendsRequestReceived(player.getName()));
        target.playSound(target.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.2f);
        return true;
    }

    public boolean accept(Player player, OfflinePlayer requester) {

        if (!friendManager.hasRequest(requester.getUniqueId(), player.getUniqueId())) {
            player.sendMessage(Messages.friendsNoRequest(nameOf(requester)));
            return false;
        }

        friendManager.removeRequest(requester.getUniqueId(), player.getUniqueId());
        friendManager.removeRequest(player.getUniqueId(), requester.getUniqueId());
        friendManager.addFriend(player.getUniqueId(), requester.getUniqueId());

        player.sendMessage(Messages.friendsNowFriends(nameOf(requester)));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.4f);

        Player online = requester.getPlayer();
        if (online != null) {
            online.sendMessage(Messages.friendsNowFriends(player.getName()));
            online.playSound(online.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.4f);
        }
        return true;
    }

    public boolean deny(Player player, OfflinePlayer requester) {

        if (!friendManager.hasRequest(requester.getUniqueId(), player.getUniqueId())) {
            player.sendMessage(Messages.friendsNoRequest(nameOf(requester)));
            return false;
        }

        friendManager.removeRequest(requester.getUniqueId(), player.getUniqueId());
        player.sendMessage(Messages.friendsRequestDenied(nameOf(requester)));

        Player online = requester.getPlayer();
        if (online != null) {
            online.sendMessage(Messages.friendsRequestDeniedBy(player.getName()));
        }
        return true;
    }

    public boolean remove(Player player, OfflinePlayer friend) {

        if (!friendManager.areFriends(player.getUniqueId(), friend.getUniqueId())) {
            player.sendMessage(Messages.friendsNotFriends(nameOf(friend)));
            return false;
        }

        friendManager.removeFriend(player.getUniqueId(), friend.getUniqueId());
        player.sendMessage(Messages.friendsRemoved(nameOf(friend)));

        Player online = friend.getPlayer();
        if (online != null) {
            online.sendMessage(Messages.friendsRemovedBy(player.getName()));
        }
        return true;
    }

    /** An online player, or one who has joined before; null if nobody by that name has played. */
    public static OfflinePlayer findPlayer(String name) {

        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }

        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        if (cached == null || !cached.hasPlayedBefore()) {
            return null;
        }
        return cached;
    }

    public static String nameOf(OfflinePlayer player) {
        String name = player.getName();
        return name == null ? "Unknown" : name;
    }
}
