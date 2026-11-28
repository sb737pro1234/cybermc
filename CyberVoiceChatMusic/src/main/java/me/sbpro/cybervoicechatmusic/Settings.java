package me.sbpro.cybervoicechatmusic;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.List;
import java.util.Locale;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import me.sbpro.cybervoicechatmusic.util.LogLevels;

/** Values from config.yml. */
public final class Settings {

    private final CyberVoiceChatMusic plugin;

    private String defaultSearchPrefix = "ytmsearch:";
    private int maxQueueSize = 250;
    private int maxVolume = 150;
    private int maxPlaylistsPerPlayer = 10;
    private int maxPlaylistSongs = 200;
    private boolean groupsRequireCreatePermission = true;
    private boolean groupsRequireSpeakPermission = true;
    private boolean debug = false;

    private String spotifyClientId = "";
    private String spotifyClientSecret = "";
    private String spotifyResolvePrefix = "ytmsearch:";
    private boolean spotifyMatchIsrc = true;
    private int spotifyMaxCollectionTracks = 100;
    private int spotifySearchResults = 10;

    private List<String> youtubeClients = new ArrayList<>();
    private String youtubeRemoteCipherUrl = "";
    private String youtubeRemoteCipherPassword = "";
    private boolean youtubeOauthEnabled = false;
    private String youtubeOauthRefreshToken = "";
    private String youtubePoToken = "";
    private String youtubeVisitorData = "";

    public Settings(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
    }

    public synchronized void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        defaultSearchPrefix = searchPrefix(config.getString("default-search", "youtube-music"), "ytmsearch:");
        maxQueueSize = Math.max(1, config.getInt("queue.max-size", 250));
        maxVolume = Math.max(1, config.getInt("queue.max-volume", 150));
        maxPlaylistsPerPlayer = Math.max(1, config.getInt("playlists.max-per-player", 10));
        maxPlaylistSongs = Math.max(1, config.getInt("playlists.max-songs", 200));
        groupsRequireCreatePermission = config.getBoolean("groups.require-create-permission", true);
        groupsRequireSpeakPermission = config.getBoolean("groups.require-speak-permission", true);
        debug = config.getBoolean("debug", false);
        LogLevels.apply(debug, plugin.getLogger());

        spotifyClientId = firstNonBlank(config.getString("spotify.client-id", ""), System.getenv("SPOTIFY_CLIENT_ID"));
        spotifyClientSecret = firstNonBlank(config.getString("spotify.client-secret", ""), System.getenv("SPOTIFY_CLIENT_SECRET"));
        String resolveWith = trim(config.getString("spotify.resolve-with", "default"));
        spotifyResolvePrefix = resolveWith.equalsIgnoreCase("default")
                ? defaultSearchPrefix
                : searchPrefix(resolveWith, defaultSearchPrefix);
        spotifyMatchIsrc = config.getBoolean("spotify.match-isrc", true);
        spotifyMaxCollectionTracks = Math.max(1, config.getInt("spotify.max-collection-tracks", 100));
        spotifySearchResults = Math.clamp(config.getInt("spotify.search-results", 10), 1, 45);

        youtubeClients = new ArrayList<>(config.getStringList("youtube.clients"));
        youtubeRemoteCipherUrl = trim(config.getString("youtube.remote-cipher.url", ""));
        youtubeRemoteCipherPassword = trim(config.getString("youtube.remote-cipher.password", ""));
        youtubeOauthEnabled = config.getBoolean("youtube.oauth.enabled", false);
        youtubeOauthRefreshToken = trim(config.getString("youtube.oauth.refresh-token", ""));
        youtubePoToken = trim(config.getString("youtube.po-token.po-token", ""));
        youtubeVisitorData = trim(config.getString("youtube.po-token.visitor-data", ""));
    }

    /** Writes only the token into config.yml as it is on disk now, so edits made while running aren't lost. */
    public synchronized void saveYoutubeRefreshToken(String token) {
        File file = new File(plugin.getDataFolder(), "config.yml");
        YamlConfiguration onDisk = YamlConfiguration.loadConfiguration(file);
        onDisk.set("youtube.oauth.refresh-token", token);
        try {
            onDisk.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not save the YouTube refresh token to config.yml", e);
        }
        plugin.getConfig().set("youtube.oauth.refresh-token", token);
        youtubeOauthRefreshToken = token;
    }

    /** soundcloud / youtube / youtube-music (and short forms) to a lavaplayer search prefix. */
    private static String searchPrefix(String name, String fallback) {
        return switch (trim(name).toLowerCase(Locale.ROOT)) {
            case "youtube", "yt", "ytsearch" -> "ytsearch:";
            case "youtube-music", "youtubemusic", "ytm", "ytmsearch" -> "ytmsearch:";
            case "soundcloud", "sc", "scsearch" -> "scsearch:";
            default -> fallback;
        };
    }

    /** Readable name of a search prefix, for menus and messages. */
    public static String sourceName(String prefix) {
        return switch (prefix) {
            case "ytsearch:" -> "YouTube";
            case "ytmsearch:" -> "YouTube Music";
            default -> "SoundCloud";
        };
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String firstNonBlank(String configValue, String envValue) {
        String value = trim(configValue);
        return !value.isEmpty() && !value.startsWith("YOUR") ? value : trim(envValue);
    }

    public synchronized String defaultSearchPrefix() { return defaultSearchPrefix; }
    public synchronized int maxQueueSize() { return maxQueueSize; }
    public synchronized int maxVolume() { return maxVolume; }
    public synchronized int maxPlaylistsPerPlayer() { return maxPlaylistsPerPlayer; }
    public synchronized int maxPlaylistSongs() { return maxPlaylistSongs; }
    public synchronized boolean groupsRequireCreatePermission() { return groupsRequireCreatePermission; }
    public synchronized boolean groupsRequireSpeakPermission() { return groupsRequireSpeakPermission; }
    public synchronized boolean debug() { return debug; }

    public synchronized String spotifyClientId() { return spotifyClientId; }
    public synchronized String spotifyClientSecret() { return spotifyClientSecret; }
    public synchronized boolean hasSpotifyCredentials() { return !spotifyClientId.isEmpty() && !spotifyClientSecret.isEmpty(); }
    public synchronized String spotifyResolvePrefix() { return spotifyResolvePrefix; }
    public synchronized boolean spotifyMatchIsrc() { return spotifyMatchIsrc; }
    public synchronized int spotifyMaxCollectionTracks() { return spotifyMaxCollectionTracks; }
    public synchronized int spotifySearchResults() { return spotifySearchResults; }

    public synchronized List<String> youtubeClients() { return List.copyOf(youtubeClients); }
    public synchronized String youtubeRemoteCipherUrl() { return youtubeRemoteCipherUrl; }
    public synchronized String youtubeRemoteCipherPassword() { return youtubeRemoteCipherPassword; }
    public synchronized boolean youtubeOauthEnabled() { return youtubeOauthEnabled; }
    public synchronized String youtubeOauthRefreshToken() { return youtubeOauthRefreshToken; }
    public synchronized String youtubePoToken() { return youtubePoToken; }
    public synchronized String youtubeVisitorData() { return youtubeVisitorData; }
}
