package me.sbpro.cybervoicechatmusic.music;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

import com.sedmelluq.discord.lavaplayer.track.AudioTrack;

import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatServerApi;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.Permissions;
import me.sbpro.cybervoicechatmusic.Settings;
import me.sbpro.cybervoicechatmusic.audio.GroupPlayer;
import me.sbpro.cybervoicechatmusic.audio.GroupSettings;
import me.sbpro.cybervoicechatmusic.audio.LoadResult;
import me.sbpro.cybervoicechatmusic.audio.LoopMode;
import me.sbpro.cybervoicechatmusic.audio.MusicManager;
import me.sbpro.cybervoicechatmusic.audio.QueueEntry;
import me.sbpro.cybervoicechatmusic.events.VoiceEvent;
import me.sbpro.cybervoicechatmusic.menu.SearchMenu;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyClient;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyCollection;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyLink;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyTrack;

/** Everything a player can do with the music. Shared by /music and the menus. Call on the main thread. */
public final class MusicController {

    public enum SearchProvider { SPOTIFY, SOURCE }

    private static final List<String> SEARCH_PREFIXES = List.of("ytsearch:", "ytmsearch:", "scsearch:");

    private final CyberVoiceChatMusic plugin;
    private final Set<UUID> killWarned = new HashSet<>();

    public MusicController(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
    }

    private MusicManager manager() {
        return plugin.musicManager();
    }

    private Settings settings() {
        return plugin.settings();
    }

    private SpotifyClient spotify() {
        return plugin.spotify();
    }

    // ---------------------------------------------------------------
    // Groups
    // ---------------------------------------------------------------

    /** The player's voice chat group, or null (no messages). */
    public Group group(Player player) {
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        if (api == null) return null;
        VoicechatConnection connection = api.getConnectionOf(player.getUniqueId());
        return connection == null || !connection.isConnected() ? null : connection.getGroup();
    }

    /** The player's voice chat group, telling them why if they don't have one. */
    public Group requireGroup(Player player) {
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        if (api == null) {
            player.sendMessage(Messages.VOICECHAT_NOT_READY);
            return null;
        }
        VoicechatConnection connection = api.getConnectionOf(player.getUniqueId());
        if (connection == null || !connection.isConnected()) {
            player.sendMessage(Messages.NOT_CONNECTED);
            return null;
        }
        Group group = connection.getGroup();
        if (group == null) {
            player.sendMessage(Messages.NOT_IN_GROUP);
        }
        return group;
    }

    /**
     * The player's group for changing the music: like {@link #requireGroup}, but in an event only the hosts
     * (and event managers) may queue or control songs.
     */
    public Group requireActionGroup(Player player) {
        Group group = requireGroup(player);
        if (group == null) return null;
        VoiceEvent event = plugin.events().get(group.getId());
        if (event != null && !plugin.events().canHost(player, event)) {
            player.sendMessage(Messages.EVENT_HOST_ONLY);
            player.playSound(Messages.SOUND_DENY);
            return null;
        }
        return group;
    }

    /** The music in the player's group, or null (no messages). */
    public GroupPlayer find(Player player) {
        Group group = group(player);
        return group == null ? null : manager().find(group.getId());
    }

    /** The music in the player's group, telling them if nothing is playing. */
    private GroupPlayer requirePlaying(Player player) {
        if (!check(player, Permissions.CONTROL)) return null;
        Group group = requireActionGroup(player);
        if (group == null) return null;
        GroupPlayer music = manager().find(group.getId());
        if (music == null || !music.busy()) {
            player.sendMessage(Messages.NOTHING_PLAYING);
            return null;
        }
        return music;
    }

    // ---------------------------------------------------------------
    // Playing
    // ---------------------------------------------------------------

    /** Plays a link (Spotify or anything lavaplayer can load) or the first search result for a song name. */
    public void play(Player player, String input, boolean next) {
        if (!check(player, Permissions.PLAY)) return;
        if (requireActionGroup(player) == null) return;
        String query = clean(input);
        if (query.isEmpty()) {
            player.sendMessage(Messages.PLAY_USAGE);
            return;
        }

        if (SpotifyLink.isSpotify(query)) {
            if (!check(player, Permissions.SPOTIFY)) return;
            playSpotify(player, query, next);
            return;
        }

        player.sendMessage(Messages.LOADING);
        manager().loader().load(identifier(query)).thenAccept(result -> sync(() -> {
            Group group = requireActionGroup(player);
            if (group == null) return;
            switch (result.type()) {
                case TRACK, SEARCH -> enqueue(player, group, List.of(QueueEntry.of(result.first(), player.getName())), next, null);
                case PLAYLIST -> {
                    List<QueueEntry> entries = new ArrayList<>();
                    for (AudioTrack track : result.tracks()) entries.add(QueueEntry.of(track, player.getName()));
                    enqueue(player, group, entries, next, result.playlistName());
                }
                case NO_MATCHES -> player.sendMessage(Messages.NO_MATCHES);
                case FAILED -> sendLoadFailed(player, result);
            }
        }));
    }

    private void playSpotify(Player player, String query, boolean next) {
        player.sendMessage(Messages.LOADING_SPOTIFY);
        manager().workers().execute(() -> {
            try {
                SpotifyLink link = spotify().parseLink(query);
                if (link == null) {
                    sync(() -> player.sendMessage(Messages.SPOTIFY_BAD_LINK));
                    return;
                }
                if (link.type() == SpotifyLink.Type.TRACK) {
                    SpotifyTrack track = spotify().track(link.id());
                    sync(() -> {
                        Group group = requireActionGroup(player);
                        if (group != null) enqueue(player, group, List.of(QueueEntry.spotify(track, player.getName())), next, null);
                    });
                    return;
                }

                SpotifyCollection collection = spotify().collection(link);
                sync(() -> {
                    if (collection.tracks().isEmpty()) {
                        player.sendMessage(Messages.SPOTIFY_EMPTY);
                        return;
                    }
                    Group group = requireActionGroup(player);
                    if (group == null) return;
                    List<QueueEntry> entries = new ArrayList<>();
                    for (SpotifyTrack track : collection.tracks()) entries.add(QueueEntry.spotify(track, player.getName()));
                    enqueue(player, group, entries, next, collection.name());
                });
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Failed to read Spotify link " + query, e);
                sync(() -> player.sendMessage(Messages.SPOTIFY_FAILED));
            }
        });
    }

    /** Queues a result picked in the search menu. */
    public void queueResult(Player player, SearchResult result, boolean next) {
        if (!check(player, Permissions.PLAY) || (result.isSpotify() && !check(player, Permissions.SPOTIFY))) return;
        Group group = requireActionGroup(player);
        if (group != null) {
            enqueue(player, group, List.of(result.toEntry(player.getName())), next, null);
        }
    }

    /** Queues ready-made entries (playlists). {@code collection}: name shown in the message, or null. */
    public void queueEntries(Player player, List<QueueEntry> entries, boolean next, String collection) {
        if (!check(player, Permissions.PLAY)) return;
        Group group = requireActionGroup(player);
        if (group != null && !entries.isEmpty()) {
            enqueue(player, group, entries, next, collection);
        }
    }

    /** True if the player has the permission; otherwise tells them. */
    public boolean check(Player player, String permission) {
        if (player.hasPermission(permission)) return true;
        player.sendMessage(Messages.NO_PERMISSION);
        player.playSound(Messages.SOUND_DENY);
        return false;
    }

    /** Adds songs, respecting the queue limit, and tells the group. {@code collection}: playlist/album name. */
    private void enqueue(Player player, Group group, List<QueueEntry> entries, boolean next, String collection) {
        GroupPlayer music = manager().getOrCreate(group);
        int max = settings().maxQueueSize();
        int room = max - music.queueSize() + (music.busy() ? 0 : 1);
        if (room <= 0) {
            player.sendMessage(Messages.queueFull(max));
            return;
        }
        List<QueueEntry> toAdd = entries.size() > room ? entries.subList(0, room) : entries;
        music.enqueue(toAdd, next);

        Component message = collection == null && toAdd.size() == 1
                ? Messages.queued(player.getName(), toAdd.getFirst(), next)
                : Messages.queuedMany(player.getName(), toAdd.size(), collection, next);
        broadcastOrTell(music, player, message);
        if (toAdd.size() < entries.size()) {
            player.sendMessage(Messages.queueTrimmed(entries.size() - toAdd.size(), max));
        }
    }

    // ---------------------------------------------------------------
    // Searching
    // ---------------------------------------------------------------

    /** The provider plain searches use: Spotify when API keys are set (and allowed), otherwise the default source. */
    public SearchProvider defaultProvider(Player player) {
        return spotify().canSearch() && player.hasPermission(Permissions.SPOTIFY) ? SearchProvider.SPOTIFY : SearchProvider.SOURCE;
    }

    /** Searches and opens the results menu. */
    public void search(Player player, String input, SearchProvider provider) {
        if (!check(player, Permissions.PLAY)) return;
        if (provider == SearchProvider.SPOTIFY && !check(player, Permissions.SPOTIFY)) return;
        String query = clean(input);
        if (query.isEmpty()) {
            player.sendMessage(Messages.SEARCH_USAGE);
            return;
        }
        if (provider == SearchProvider.SPOTIFY && !spotify().canSearch()) {
            player.sendMessage(Messages.SPOTIFY_SEARCH_NEEDS_KEYS);
            provider = SearchProvider.SOURCE;
        }
        SearchProvider used = provider;
        player.sendMessage(Messages.searching(query, providerName(used)));

        if (used == SearchProvider.SPOTIFY) {
            manager().workers().execute(() -> {
                try {
                    List<SearchResult> results = new ArrayList<>();
                    for (SpotifyTrack track : spotify().search(query)) results.add(SearchResult.of(track));
                    sync(() -> showResults(player, query, used, results));
                } catch (Exception e) {
                    plugin.getLogger().log(Level.WARNING, "Spotify search failed for '" + query + "'", e);
                    sync(() -> player.sendMessage(Messages.SPOTIFY_SEARCH_FAILED));
                }
            });
            return;
        }

        String identifier = SEARCH_PREFIXES.stream().anyMatch(query::startsWith) ? query : settings().defaultSearchPrefix() + query;
        manager().loader().load(identifier).thenAccept(result -> sync(() -> {
            if (result.type() == LoadResult.Type.FAILED) {
                sendLoadFailed(player, result);
                return;
            }
            List<SearchResult> results = new ArrayList<>();
            for (AudioTrack track : result.tracks()) {
                if (results.size() >= SearchMenu.RESULT_SLOTS) break;
                results.add(SearchResult.of(track));
            }
            showResults(player, query, used, results);
        }));
    }

    private void showResults(Player player, String query, SearchProvider provider, List<SearchResult> results) {
        if (!player.isOnline()) return;
        if (results.isEmpty()) {
            player.sendMessage(Messages.NO_MATCHES);
            return;
        }
        new SearchMenu(plugin, query, provider, results).open(player);
    }

    public String providerName(SearchProvider provider) {
        return provider == SearchProvider.SPOTIFY ? "Spotify" : Settings.sourceName(settings().defaultSearchPrefix());
    }

    // ---------------------------------------------------------------
    // Controls
    // ---------------------------------------------------------------

    public void togglePause(Player player) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        setPaused(player, music, !music.isPaused());
    }

    public void pause(Player player, boolean paused) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        if (music.isPaused() == paused) {
            player.sendMessage(paused ? Messages.ALREADY_PAUSED : Messages.NOT_PAUSED);
            return;
        }
        setPaused(player, music, paused);
    }

    private void setPaused(Player player, GroupPlayer music, boolean paused) {
        music.setPaused(paused);
        music.broadcast(paused ? Messages.paused(player.getName()) : Messages.resumed(player.getName()));
    }

    public void skip(Player player) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        QueueEntry skipped = music.current();
        music.broadcast(Messages.skipped(player.getName(), skipped));
        music.skip();
    }

    /** Skips to a queued song (1 = next up). */
    public void skipTo(Player player, int position) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        QueueEntry entry = entryAt(player, music, position);
        if (entry != null) skipTo(player, music, entry);
    }

    public void skipTo(Player player, QueueEntry entry) {
        GroupPlayer music = requirePlaying(player);
        if (music != null) skipTo(player, music, entry);
    }

    private void skipTo(Player player, GroupPlayer music, QueueEntry entry) {
        if (music.skipTo(entry)) {
            music.broadcast(Messages.skippedTo(player.getName(), entry));
        } else {
            player.sendMessage(Messages.NOT_IN_QUEUE);
        }
    }

    public void stop(Player player) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        music.broadcast(Messages.stopped(player.getName()));
        music.stop();
    }

    public void setVolume(Player player, int volume) {
        if (!check(player, Permissions.VOLUME)) return;
        Group group = requireActionGroup(player);
        if (group == null) return;
        int max = settings().maxVolume();
        if (volume < 0 || volume > max) {
            player.sendMessage(Messages.invalidRange(0, max));
            return;
        }
        manager().settings(group.getId()).volume = volume;
        GroupPlayer music = manager().find(group.getId());
        if (music != null) music.applyVolume();
        broadcastOrTell(music, player, Messages.volumeSet(player.getName(), volume));
    }

    public void changeVolume(Player player, int change) {
        if (!check(player, Permissions.VOLUME)) return;
        Group group = requireActionGroup(player);
        if (group == null) return;
        int volume = Math.clamp(manager().settings(group.getId()).volume + change, 0, settings().maxVolume());
        setVolume(player, volume);
    }

    public void setBassBoost(Player player, int percent) {
        if (!check(player, Permissions.VOLUME)) return;
        Group group = requireActionGroup(player);
        if (group == null) return;
        if (percent < 0 || percent > 200) {
            player.sendMessage(Messages.invalidRange(0, 200));
            return;
        }
        manager().settings(group.getId()).bassBoost = percent;
        GroupPlayer music = manager().find(group.getId());
        if (music != null) music.applyBassBoost();
        broadcastOrTell(music, player, Messages.bassBoostSet(player.getName(), percent));
    }

    public void changeBassBoost(Player player, int change) {
        if (!check(player, Permissions.VOLUME)) return;
        Group group = requireActionGroup(player);
        if (group == null) return;
        setBassBoost(player, Math.clamp(manager().settings(group.getId()).bassBoost + change, 0, 200));
    }

    public void setLoop(Player player, LoopMode mode) {
        if (!check(player, Permissions.CONTROL)) return;
        Group group = requireActionGroup(player);
        if (group == null) return;
        manager().settings(group.getId()).loop = mode;
        broadcastOrTell(manager().find(group.getId()), player, Messages.loopSet(player.getName(), mode));
    }

    public void cycleLoop(Player player) {
        if (!check(player, Permissions.CONTROL)) return;
        Group group = requireActionGroup(player);
        if (group == null) return;
        setLoop(player, manager().settings(group.getId()).loop.next());
    }

    public void shuffle(Player player) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        if (music.queueSize() < 2) {
            player.sendMessage(Messages.QUEUE_TOO_SMALL);
            return;
        }
        music.broadcast(Messages.shuffled(player.getName(), music.shuffle()));
    }

    public void clear(Player player) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        if (music.queueSize() == 0) {
            player.sendMessage(Messages.QUEUE_EMPTY);
            return;
        }
        music.broadcast(Messages.cleared(player.getName(), music.clearQueue()));
    }

    /** Removes a queued song (1 = next up). */
    public void remove(Player player, int position) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        QueueEntry entry = entryAt(player, music, position);
        if (entry != null) remove(player, entry);
    }

    public void remove(Player player, QueueEntry entry) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        if (music.remove(entry)) {
            music.broadcast(Messages.removed(player.getName(), entry));
        } else {
            player.sendMessage(Messages.NOT_IN_QUEUE);
        }
    }

    public void moveToFront(Player player, QueueEntry entry) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        if (music.moveToFront(entry)) {
            music.broadcast(Messages.movedNext(player.getName(), entry));
        } else {
            player.sendMessage(Messages.NOT_IN_QUEUE);
        }
    }

    public void seek(Player player, long positionMs) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        if (music.seek(positionMs)) {
            music.broadcast(Messages.seeked(player.getName(), music.position()));
        } else {
            player.sendMessage(Messages.NOT_SEEKABLE);
        }
    }

    public void seekBy(Player player, long changeMs) {
        GroupPlayer music = requirePlaying(player);
        if (music == null) return;
        seek(player, music.position() + changeMs);
    }

    /** Force-stops a broken player. Asks first, like SimpleVoiceChatMusic did. */
    public void kill(Player player) {
        if (!check(player, Permissions.KILL)) return;
        Group group = requireActionGroup(player);
        if (group == null) return;
        GroupPlayer music = manager().find(group.getId());
        if (music == null) {
            player.sendMessage(Messages.NOTHING_PLAYING);
            return;
        }
        if (killWarned.add(player.getUniqueId())) {
            player.sendMessage(Messages.KILL_CONFIRM);
            return;
        }
        killWarned.remove(player.getUniqueId());
        music.broadcast(Messages.killed(player.getName()));
        music.destroy();
    }

    public void nowPlaying(Player player) {
        Group group = requireGroup(player);
        if (group == null) return;
        GroupPlayer music = manager().find(group.getId());
        QueueEntry current = music == null ? null : music.current();
        if (current == null) {
            player.sendMessage(Messages.NOTHING_PLAYING);
            return;
        }
        GroupSettings groupSettings = music.settings();
        player.sendMessage(Messages.nowPlayingDetails(current, music.position(), music.isPaused(),
                groupSettings, music.queueSize()));
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private QueueEntry entryAt(Player player, GroupPlayer music, int position) {
        List<QueueEntry> queue = music.queue();
        if (queue.isEmpty()) {
            player.sendMessage(Messages.QUEUE_EMPTY);
            return null;
        }
        if (position < 1 || position > queue.size()) {
            player.sendMessage(Messages.invalidRange(1, queue.size()));
            return null;
        }
        return queue.get(position - 1);
    }

    /** Group members hear about it if music is going; otherwise only the player is told. */
    private static void broadcastOrTell(GroupPlayer music, Player player, Component message) {
        if (music != null && !music.destroyed()) {
            music.broadcast(message);
        } else {
            player.sendMessage(message);
        }
    }

    private void sendLoadFailed(Player player, LoadResult result) {
        if (result.error() != null && result.error().severity != com.sedmelluq.discord.lavaplayer.tools.FriendlyException.Severity.COMMON) {
            plugin.getLogger().log(Level.WARNING, "Failed to load track", result.error());
            player.sendMessage(Messages.loadFailed(null));
        } else {
            player.sendMessage(Messages.loadFailed(result.error() == null ? null : result.error().getMessage()));
        }
    }

    /** Text without surrounding spaces or quotes. */
    public static String clean(String input) {
        String text = input == null ? "" : input.trim();
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            text = text.substring(1, text.length() - 1).trim();
        }
        return text;
    }

    /** Links and "ytsearch:" style searches as-is; anything else searches the default source. */
    public String identifier(String query) {
        if (SEARCH_PREFIXES.stream().anyMatch(query::startsWith)) return query;
        if (query.startsWith("id:")) return query.substring(3);
        if (query.startsWith("http://") || query.startsWith("https://")) return query;
        return settings().defaultSearchPrefix() + query;
    }

    private void sync(Runnable task) {
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }
}
