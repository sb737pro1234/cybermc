package me.sbpro.cybervoicechatmusic.audio;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.sedmelluq.discord.lavaplayer.player.AudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.player.DefaultAudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.source.AudioSourceManagers;
import com.sedmelluq.discord.lavaplayer.source.soundcloud.SoundCloudAudioSourceManager;

import de.maxhenkel.voicechat.api.Group;
import dev.lavalink.youtube.YoutubeAudioSourceManager;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;

/** Owns lavaplayer and one {@link GroupPlayer} per voice chat group that has music going. */
public final class MusicManager {

    private final CyberVoiceChatMusic plugin;
    private final Logger logger;
    private final AudioPlayerManager playerManager;
    private final YoutubeAudioSourceManager youtube;
    private final TrackLoader loader;
    private final ExecutorService workers;

    private final Map<UUID, GroupPlayer> players = new ConcurrentHashMap<>();
    private final Map<UUID, GroupSettings> settings = new ConcurrentHashMap<>();

    public MusicManager(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();

        AtomicInteger threadCount = new AtomicInteger();
        this.workers = Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "CyberMusic-Worker-" + threadCount.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });

        logger.info("Loading audio sources...");
        playerManager = new DefaultAudioPlayerManager();
        playerManager.getConfiguration().setFilterHotSwapEnabled(true);

        youtube = YoutubeSourceFactory.create(plugin.settings(), logger);
        playerManager.registerSourceManager(youtube);
        playerManager.registerSourceManager(SoundCloudAudioSourceManager.builder().withFilterOutPreviewTracks(true).build());
        // Everything else (Bandcamp, Vimeo, Twitch, HTTP links, ...), minus lavaplayer's old broken YouTube source
        AudioSourceManagers.registerRemoteSources(playerManager,
                com.sedmelluq.discord.lavaplayer.source.youtube.YoutubeAudioSourceManager.class,
                SoundCloudAudioSourceManager.class);

        loader = new TrackLoader(playerManager, plugin.settings());
        logger.info("Loaded all audio sources.");
    }

    /** The group's player if music is going, otherwise null. */
    public GroupPlayer find(UUID groupId) {
        GroupPlayer player = players.get(groupId);
        return player == null || player.destroyed() ? null : player;
    }

    /** The group's player, starting one if needed. Call on the main thread. */
    public GroupPlayer getOrCreate(Group group) {
        GroupPlayer existing = find(group.getId());
        if (existing != null) {
            return existing;
        }
        GroupPlayer created = new GroupPlayer(plugin, this, group, playerManager.createPlayer(), settings(group.getId()));
        players.put(group.getId(), created);
        return created;
    }

    void remove(GroupPlayer player) {
        players.remove(player.groupId(), player);
    }

    public GroupSettings settings(UUID groupId) {
        return settings.computeIfAbsent(groupId, id -> new GroupSettings());
    }

    public List<GroupPlayer> activePlayers() {
        return List.copyOf(players.values());
    }

    public TrackLoader loader() {
        return loader;
    }

    public ExecutorService workers() {
        return workers;
    }

    /** Saves the YouTube OAuth refresh token to config.yml once someone has signed in. */
    public void persistOauthToken() {
        if (!plugin.settings().youtubeOauthEnabled()) {
            return;
        }
        String token = youtube.getOauth2RefreshToken();
        if (token != null && !token.isEmpty() && !token.equals(plugin.settings().youtubeOauthRefreshToken())) {
            plugin.settings().saveYoutubeRefreshToken(token);
            logger.info("YouTube: signed in - refresh token saved to config.yml, you won't need to sign in again.");
        }
    }

    public void shutdown() {
        for (GroupPlayer player : activePlayers()) {
            player.destroy();
        }
        players.clear();
        workers.shutdownNow();
        try {
            playerManager.shutdown();
        } catch (Exception e) {
            logger.log(Level.FINE, "lavaplayer shutdown failed", e);
        }
    }
}
