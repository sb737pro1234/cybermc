package me.sbpro.cybervoicechatmusic.events;

import java.util.regex.Pattern;

import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatServerApi;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.Permissions;
import me.sbpro.cybervoicechatmusic.playlist.Playlist;

/** Everything a player can do with events. Shared by /music event and the events menu. Main thread. */
public final class EventService {

    /** Letters, numbers, _ and -, so names work as command arguments. */
    public static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_-]{1,24}");

    private final CyberVoiceChatMusic plugin;

    public EventService(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
    }

    private EventManager manager() {
        return plugin.events();
    }

    public boolean canManage(Player player) {
        return player.hasPermission(Permissions.EVENT_MANAGE);
    }

    public boolean canJoin(Player player) {
        return player.hasPermission(Permissions.EVENT_JOIN) || canManage(player);
    }

    /** The event by name, telling the player if there isn't one. */
    public VoiceEvent require(Player player, String name) {
        VoiceEvent event = manager().find(name);
        if (event == null) player.sendMessage(Messages.eventNotFound(name));
        return event;
    }

    /** The event the player is in, or null (no message). */
    public VoiceEvent current(Player player) {
        Group group = plugin.controller().group(player);
        return group == null ? null : manager().get(group.getId());
    }

    public VoiceEvent create(Player player, String name, String password) {
        if (!plugin.controller().check(player, Permissions.EVENT_MANAGE)) return null;
        if (!VALID_NAME.matcher(name).matches()) {
            player.sendMessage(Messages.EVENT_BAD_NAME);
            return null;
        }
        if (manager().find(name) != null) {
            player.sendMessage(Messages.eventNameTaken(name));
            return null;
        }
        if (!connected(player)) return null;

        VoiceEvent event = manager().create(player, name, password);
        if (event == null) {
            player.sendMessage(Messages.VOICECHAT_NOT_READY);
            return null;
        }
        player.sendMessage(Messages.eventCreated(event));
        Bukkit.broadcast(Messages.eventAnnouncement(event, player.getName()), Permissions.EVENT_JOIN);
        return event;
    }

    public void join(Player player, VoiceEvent event) {
        if (!canJoin(player)) {
            plugin.controller().check(player, Permissions.EVENT_JOIN);
            return;
        }
        if (!connected(player)) return;
        if (manager().join(player, event)) {
            player.sendMessage(Messages.eventJoined(event, manager().canHost(player, event)));
        } else {
            player.sendMessage(Messages.EVENT_GONE);
        }
    }

    public void leave(Player player) {
        VoiceEvent event = current(player);
        if (event == null) {
            player.sendMessage(Messages.NOT_IN_EVENT);
            return;
        }
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        VoicechatConnection connection = api == null ? null : api.getConnectionOf(player.getUniqueId());
        if (connection != null) connection.setGroup(null);
        player.sendMessage(Messages.eventLeft(event));
    }

    public void end(Player player, VoiceEvent event) {
        if (!plugin.controller().check(player, Permissions.EVENT_MANAGE)) return;
        // Tell the members before they're removed from the group
        tellMembers(event, Messages.eventEnded(event, player.getName()));
        manager().end(event);
        player.sendMessage(Messages.eventEndedSelf(event));
    }

    private void tellMembers(VoiceEvent event, net.kyori.adventure.text.Component message) {
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        if (api == null) return;
        for (Player online : Bukkit.getOnlinePlayers()) {
            VoicechatConnection connection = api.getConnectionOf(online.getUniqueId());
            if (connection != null && connection.getGroup() != null && connection.getGroup().getId().equals(event.groupId())) {
                online.sendMessage(message);
            }
        }
    }

    /**
     * Sets the playlist the event loops while anyone is in it ({@code playlistName} null = stop looping).
     * Hosts and event managers only.
     */
    public void setPlaylist(Player player, VoiceEvent event, String playlistName, boolean shuffle) {
        if (!manager().canHost(player, event)) {
            player.sendMessage(Messages.EVENT_HOST_ONLY);
            return;
        }
        if (playlistName == null) {
            manager().setPlaylist(event, null, false);
            player.sendMessage(Messages.eventPlaylistCleared(event));
            return;
        }
        Playlist playlist = plugin.playlists().find(playlistName);
        if (playlist == null) {
            player.sendMessage(Messages.playlistNotFound(playlistName));
            return;
        }
        if (playlist.size() == 0) {
            player.sendMessage(Messages.PLAYLIST_EMPTY);
            return;
        }
        manager().setPlaylist(event, playlist, shuffle);
        player.sendMessage(Messages.eventPlaylistSet(event, playlist, shuffle));
    }

    /** Hosts can talk and control the music. Managers and existing hosts may add hosts. */
    public void setHost(Player player, VoiceEvent event, String targetName, boolean host) {
        if (!manager().canHost(player, event)) {
            player.sendMessage(Messages.EVENT_HOST_ONLY);
            return;
        }
        Player online = Bukkit.getPlayerExact(targetName);
        OfflinePlayer target = online != null ? online : Bukkit.getOfflinePlayerIfCached(targetName);
        if (target == null) {
            player.sendMessage(Messages.playerNotFound(targetName));
            return;
        }
        boolean changed = host ? manager().addHost(event, target.getUniqueId()) : manager().removeHost(event, target.getUniqueId());
        String name = target.getName() == null ? targetName : target.getName();
        player.sendMessage(changed
                ? (host ? Messages.hostAdded(name, event) : Messages.hostRemoved(name, event))
                : (host ? Messages.alreadyHost(name) : Messages.notHost(name)));
        if (changed && online != null && online != player) {
            online.sendMessage(host ? Messages.youAreHost(event) : Messages.youAreNoLongerHost(event));
        }
    }

    private boolean connected(Player player) {
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        if (api == null) {
            player.sendMessage(Messages.VOICECHAT_NOT_READY);
            return false;
        }
        VoicechatConnection connection = api.getConnectionOf(player.getUniqueId());
        if (connection == null || !connection.isConnected()) {
            player.sendMessage(Messages.NOT_CONNECTED);
            return false;
        }
        return true;
    }
}
