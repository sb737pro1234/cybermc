package me.sbpro.cybervoicechatmusic.playlist;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;

import com.sedmelluq.discord.lavaplayer.track.AudioTrack;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.Permissions;
import me.sbpro.cybervoicechatmusic.audio.GroupPlayer;
import me.sbpro.cybervoicechatmusic.audio.QueueEntry;
import me.sbpro.cybervoicechatmusic.music.MusicController;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyCollection;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyLink;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyTrack;

/** Everything a player can do with playlists. Shared by /music playlist and the menus. Call on the main thread. */
public final class PlaylistService {

    private final CyberVoiceChatMusic plugin;

    public PlaylistService(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
    }

    private PlaylistManager manager() {
        return plugin.playlists();
    }

    private MusicController controller() {
        return plugin.controller();
    }

    // ---------------------------------------------------------------
    // Permission helpers
    // ---------------------------------------------------------------

    public boolean canView(Player player) {
        return player.hasPermission(Permissions.PLAYLIST);
    }

    /** Can create playlists at all. */
    public boolean canCreate(Player player) {
        return player.hasPermission(Permissions.PLAYLIST_EDIT);
    }

    /** Can change this playlist: own it with the edit permission, or have the others permission. */
    public boolean canEdit(Player player, Playlist playlist) {
        if (player.hasPermission(Permissions.PLAYLIST_OTHERS)) return true;
        return player.hasPermission(Permissions.PLAYLIST_EDIT) && playlist.owner().equals(player.getUniqueId());
    }

    /** Playlists this player may add songs to. */
    public List<Playlist> editable(Player player) {
        List<Playlist> list = new ArrayList<>();
        for (Playlist playlist : manager().all()) {
            if (canEdit(player, playlist)) list.add(playlist);
        }
        return list;
    }

    private boolean requireEdit(Player player, Playlist playlist) {
        if (!manager().exists(playlist)) {
            player.sendMessage(Messages.PLAYLIST_GONE);
            return false;
        }
        if (!canEdit(player, playlist)) {
            player.sendMessage(Messages.PLAYLIST_NOT_YOURS);
            player.playSound(Messages.SOUND_DENY);
            return false;
        }
        return true;
    }

    /** The playlist by name, telling the player if it doesn't exist. */
    public Playlist require(Player player, String name) {
        Playlist playlist = manager().find(name);
        if (playlist == null) player.sendMessage(Messages.playlistNotFound(name));
        return playlist;
    }

    // ---------------------------------------------------------------
    // Create / rename / delete
    // ---------------------------------------------------------------

    /** Creates a playlist; null (after telling the player) if not allowed or the name is bad/taken. */
    public Playlist create(Player player, String name) {
        if (!controller().check(player, Permissions.PLAYLIST_EDIT)) return null;
        if (!validName(player, name)) return null;

        int max = plugin.settings().maxPlaylistsPerPlayer();
        if (!player.hasPermission(Permissions.PLAYLIST_OTHERS) && manager().countOwnedBy(player.getUniqueId()) >= max) {
            player.sendMessage(Messages.playlistLimit(max));
            return null;
        }
        Playlist playlist = manager().create(name, player.getUniqueId(), player.getName());
        player.sendMessage(Messages.playlistCreated(playlist));
        return playlist;
    }

    public boolean rename(Player player, Playlist playlist, String name) {
        if (!requireEdit(player, playlist)) return false;
        if (playlist.name().equals(name)) return true;
        // Changing only the capitals of its own name is fine; otherwise the name must be free
        boolean sameName = playlist.name().equalsIgnoreCase(name);
        if (!sameName && !validName(player, name)) return false;
        String old = playlist.name();
        manager().rename(playlist, name);
        player.sendMessage(Messages.playlistRenamed(old, name));
        return true;
    }

    public boolean delete(Player player, Playlist playlist) {
        if (!requireEdit(player, playlist)) return false;
        manager().delete(playlist);
        player.sendMessage(Messages.playlistDeleted(playlist.name()));
        return true;
    }

    private boolean validName(Player player, String name) {
        if (!PlaylistManager.VALID_NAME.matcher(name).matches()) {
            player.sendMessage(Messages.PLAYLIST_BAD_NAME);
            return false;
        }
        if (manager().find(name) != null) {
            player.sendMessage(Messages.playlistNameTaken(name));
            return false;
        }
        return true;
    }

    // ---------------------------------------------------------------
    // Songs
    // ---------------------------------------------------------------

    /** Adds songs, respecting the size limit. */
    public void addSongs(Player player, Playlist playlist, List<SavedSong> songs) {
        if (!requireEdit(player, playlist)) return;
        List<SavedSong> playable = new ArrayList<>();
        for (SavedSong song : songs) if (song.playable()) playable.add(song);
        if (playable.isEmpty()) {
            player.sendMessage(Messages.PLAYLIST_NOTHING_TO_ADD);
            return;
        }

        int max = plugin.settings().maxPlaylistSongs();
        int room = max - playlist.size();
        if (room <= 0) {
            player.sendMessage(Messages.playlistFull(playlist, max));
            return;
        }
        List<SavedSong> toAdd = playable.size() > room ? playable.subList(0, room) : playable;
        manager().addSongs(playlist, toAdd);
        player.sendMessage(toAdd.size() == 1
                ? Messages.playlistSongAdded(toAdd.getFirst(), playlist)
                : Messages.playlistSongsAdded(toAdd.size(), playlist));
        if (toAdd.size() < playable.size()) {
            player.sendMessage(Messages.playlistTrimmed(playable.size() - toAdd.size(), max));
        }
    }

    /** Adds the song playing in the player's group. */
    public void addCurrent(Player player, Playlist playlist) {
        QueueEntry current = currentSong(player);
        if (current != null) addSongs(player, playlist, List.of(SavedSong.of(current)));
    }

    /** The song playing in the player's group, telling them if there isn't one. */
    public QueueEntry currentSong(Player player) {
        GroupPlayer music = controller().find(player);
        QueueEntry current = music == null ? null : music.current();
        if (current == null) player.sendMessage(Messages.NOTHING_PLAYING);
        return current;
    }

    /** Adds a link (Spotify song/album/playlist/artist, YouTube playlist, ...) or the first result for a name. */
    public void addQuery(Player player, Playlist playlist, String input) {
        if (!requireEdit(player, playlist)) return;
        String query = MusicController.clean(input);
        if (query.isEmpty()) {
            addCurrent(player, playlist);
            return;
        }

        if (SpotifyLink.isSpotify(query)) {
            if (!controller().check(player, Permissions.SPOTIFY)) return;
            player.sendMessage(Messages.LOADING_SPOTIFY);
            plugin.musicManager().workers().execute(() -> {
                try {
                    SpotifyLink link = plugin.spotify().parseLink(query);
                    if (link == null) {
                        sync(() -> player.sendMessage(Messages.SPOTIFY_BAD_LINK));
                        return;
                    }
                    List<SavedSong> songs = new ArrayList<>();
                    if (link.type() == SpotifyLink.Type.TRACK) {
                        songs.add(SavedSong.of(plugin.spotify().track(link.id())));
                    } else {
                        SpotifyCollection collection = plugin.spotify().collection(link);
                        for (SpotifyTrack track : collection.tracks()) songs.add(SavedSong.of(track));
                    }
                    sync(() -> addSongs(player, playlist, songs));
                } catch (Exception e) {
                    plugin.getLogger().log(Level.WARNING, "Failed to read Spotify link " + query, e);
                    sync(() -> player.sendMessage(Messages.SPOTIFY_FAILED));
                }
            });
            return;
        }

        player.sendMessage(Messages.LOADING);
        plugin.musicManager().loader().load(controller().identifier(query)).thenAccept(result -> sync(() -> {
            switch (result.type()) {
                case TRACK, SEARCH -> addSongs(player, playlist, List.of(SavedSong.of(QueueEntry.of(result.first(), player.getName()))));
                case PLAYLIST -> {
                    List<SavedSong> songs = new ArrayList<>();
                    for (AudioTrack track : result.tracks()) songs.add(SavedSong.of(QueueEntry.of(track, player.getName())));
                    addSongs(player, playlist, songs);
                }
                case NO_MATCHES -> player.sendMessage(Messages.NO_MATCHES);
                case FAILED -> player.sendMessage(Messages.loadFailed(result.error() == null ? null : result.error().getMessage()));
            }
        }));
    }

    public void removeSong(Player player, Playlist playlist, SavedSong song) {
        if (!requireEdit(player, playlist)) return;
        if (manager().removeSong(playlist, song)) {
            player.sendMessage(Messages.playlistSongRemoved(song, playlist));
        } else {
            player.sendMessage(Messages.NOT_IN_PLAYLIST);
        }
    }

    /** Removes a song by position (1 = first). */
    public void removeSong(Player player, Playlist playlist, int position) {
        List<SavedSong> songs = playlist.songs();
        if (position < 1 || position > songs.size()) {
            player.sendMessage(songs.isEmpty() ? Messages.PLAYLIST_EMPTY : Messages.invalidRange(1, songs.size()));
            return;
        }
        removeSong(player, playlist, songs.get(position - 1));
    }

    public void clear(Player player, Playlist playlist) {
        if (!requireEdit(player, playlist)) return;
        manager().clear(playlist);
        player.sendMessage(Messages.playlistCleared(playlist));
    }

    // ---------------------------------------------------------------
    // Playing
    // ---------------------------------------------------------------

    /** Queues the whole playlist in the player's voice chat group. */
    public void play(Player player, Playlist playlist, boolean shuffle) {
        if (!controller().check(player, Permissions.PLAYLIST)) return;
        if (!manager().exists(playlist)) {
            player.sendMessage(Messages.PLAYLIST_GONE);
            return;
        }
        List<SavedSong> songs = new ArrayList<>(playlist.songs());
        if (songs.isEmpty()) {
            player.sendMessage(Messages.PLAYLIST_EMPTY);
            return;
        }
        if (songs.stream().anyMatch(SavedSong::isSpotify) && !controller().check(player, Permissions.SPOTIFY)) return;
        if (shuffle) Collections.shuffle(songs);

        List<QueueEntry> entries = new ArrayList<>();
        for (SavedSong song : songs) entries.add(song.toEntry(player.getName()));
        controller().queueEntries(player, entries, false, playlist.name());
    }

    /** Queues one song from a playlist. */
    public void playSong(Player player, SavedSong song, boolean next) {
        if (!controller().check(player, Permissions.PLAYLIST)) return;
        if (song.isSpotify() && !controller().check(player, Permissions.SPOTIFY)) return;
        controller().queueEntries(player, List.of(song.toEntry(player.getName())), next, null);
    }

    private void sync(Runnable task) {
        if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, task);
    }
}
