package me.sbpro.cybervoicechatmusic.playlist;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.regex.Pattern;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyTrack;

/** Loads and saves playlists.yml. Call on the main thread. */
public final class PlaylistManager {

    /** Letters, numbers, _ and -, so names work as command arguments. */
    public static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_-]{1,24}");

    private final CyberVoiceChatMusic plugin;
    private final File file;
    private final Map<String, Playlist> playlists = new LinkedHashMap<>();

    public PlaylistManager(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "playlists.yml");
    }

    public void load() {
        playlists.clear();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("playlists");
        if (root == null) return;

        for (String id : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(id);
            if (section == null) continue;
            try {
                Playlist playlist = new Playlist(id, section.getString("name", id),
                        UUID.fromString(section.getString("owner", "")), section.getString("owner-name", "?"));
                for (Map<?, ?> map : section.getMapList("songs")) {
                    SavedSong song = readSong(map);
                    if (song != null) playlist.add(song);
                }
                playlists.put(id, playlist);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipping broken playlist '" + id + "' in playlists.yml: " + e.getMessage());
            }
        }
        plugin.getLogger().info("Loaded " + playlists.size() + " playlists.");
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Playlist playlist : playlists.values()) {
            String path = "playlists." + playlist.id();
            yaml.set(path + ".name", playlist.name());
            yaml.set(path + ".owner", playlist.owner().toString());
            yaml.set(path + ".owner-name", playlist.ownerName());
            List<Map<String, Object>> songs = new ArrayList<>();
            for (SavedSong song : playlist.songs()) songs.add(writeSong(song));
            yaml.set(path + ".songs", songs);
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save playlists.yml", e);
        }
    }

    // ---------------------------------------------------------------
    // Lookups
    // ---------------------------------------------------------------

    /** By name, ignoring case. */
    public Playlist find(String name) {
        for (Playlist playlist : playlists.values()) {
            if (playlist.name().equalsIgnoreCase(name)) return playlist;
        }
        return null;
    }

    /** Still saved? (menus can hold a playlist that was deleted meanwhile) */
    public boolean exists(Playlist playlist) {
        return playlists.get(playlist.id()) == playlist;
    }

    /** All playlists, A-Z. */
    public List<Playlist> all() {
        List<Playlist> list = new ArrayList<>(playlists.values());
        list.sort(Comparator.comparing(playlist -> playlist.name().toLowerCase(Locale.ROOT)));
        return list;
    }

    public int countOwnedBy(UUID owner) {
        int count = 0;
        for (Playlist playlist : playlists.values()) {
            if (playlist.owner().equals(owner)) count++;
        }
        return count;
    }

    // ---------------------------------------------------------------
    // Changes (each saves straight away)
    // ---------------------------------------------------------------

    public Playlist create(String name, UUID owner, String ownerName) {
        String id = UUID.randomUUID().toString();
        Playlist playlist = new Playlist(id, name, owner, ownerName);
        playlists.put(id, playlist);
        save();
        return playlist;
    }

    public void delete(Playlist playlist) {
        playlists.remove(playlist.id());
        save();
    }

    public void rename(Playlist playlist, String name) {
        playlist.name(name);
        save();
    }

    public void addSongs(Playlist playlist, List<SavedSong> songs) {
        for (SavedSong song : songs) playlist.add(song);
        save();
    }

    public boolean removeSong(Playlist playlist, SavedSong song) {
        boolean removed = playlist.remove(song);
        if (removed) save();
        return removed;
    }

    public void clear(Playlist playlist) {
        playlist.clearSongs();
        save();
    }

    /** Keeps owner names current after name changes. */
    public void updateOwnerName(UUID owner, String name) {
        boolean changed = false;
        for (Playlist playlist : playlists.values()) {
            if (playlist.owner().equals(owner) && !playlist.ownerName().equals(name)) {
                playlist.ownerName(name);
                changed = true;
            }
        }
        if (changed) save();
    }

    // ---------------------------------------------------------------
    // YAML
    // ---------------------------------------------------------------

    private static Map<String, Object> writeSong(SavedSong song) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("title", song.title());
        map.put("author", song.author());
        map.put("length", song.length());
        map.put("source", song.sourceName());
        if (song.uri() != null) map.put("uri", song.uri());
        SpotifyTrack spotify = song.spotify();
        if (spotify != null) {
            Map<String, Object> s = new LinkedHashMap<>();
            if (spotify.id() != null) s.put("id", spotify.id());
            s.put("title", spotify.title());
            s.put("artists", spotify.artists());
            if (spotify.album() != null) s.put("album", spotify.album());
            s.put("duration", spotify.durationMs());
            if (spotify.isrc() != null) s.put("isrc", spotify.isrc());
            map.put("spotify", s);
        }
        return map;
    }

    private static SavedSong readSong(Map<?, ?> map) {
        Object spotify = map.get("spotify");
        if (spotify instanceof Map<?, ?> s) {
            List<String> artists = new ArrayList<>();
            if (s.get("artists") instanceof List<?> list) {
                for (Object artist : list) artists.add(String.valueOf(artist));
            }
            return SavedSong.spotify(string(s.get("id")), string(s.get("title")), artists, string(s.get("album")),
                    number(s.get("duration")), string(s.get("isrc")));
        }
        String title = string(map.get("title"));
        String uri = string(map.get("uri"));
        if (title == null || uri == null) return null;
        return new SavedSong(title, String.valueOf(map.get("author")), number(map.get("length")),
                String.valueOf(map.get("source")), uri, null);
    }

    private static String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0;
    }
}
