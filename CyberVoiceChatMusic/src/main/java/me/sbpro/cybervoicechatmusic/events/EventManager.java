package me.sbpro.cybervoicechatmusic.events;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatServerApi;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.Permissions;
import me.sbpro.cybervoicechatmusic.audio.GroupPlayer;
import me.sbpro.cybervoicechatmusic.audio.QueueEntry;
import me.sbpro.cybervoicechatmusic.playlist.Playlist;
import me.sbpro.cybervoicechatmusic.playlist.SavedSong;

/**
 * Running events, saved in events.yml so they come back after a restart (their voice chat groups are created again
 * once voice chat has started). Events with a playlist loop it while anyone is in the group.
 *
 * <p>Lookups are thread-safe because the voice chat thread checks them for every microphone packet; everything
 * else runs on the main thread.</p>
 */
public final class EventManager {

    /** Wait this long before starting a playlist event's music again (after it stopped or failed). */
    private static final long RESTART_DELAY_MS = 60_000;

    private final CyberVoiceChatMusic plugin;
    private final File file;
    private final Map<UUID, VoiceEvent> events = new ConcurrentHashMap<>();
    /** Last time each event's auto-play was started, by event name (lowercase). */
    private final Map<String, Long> lastAutoplayStart = new HashMap<>();
    private boolean restored;

    public EventManager(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "events.yml");
    }

    // ---------------------------------------------------------------
    // Saving / restoring
    // ---------------------------------------------------------------

    /** Creates the saved events' groups again. Runs once, when voice chat is ready. */
    public void restore() {
        if (restored) return;
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        if (api == null) return;
        restored = true;

        ConfigurationSection root = YamlConfiguration.loadConfiguration(file).getConfigurationSection("events");
        if (root == null) return;
        int count = 0;
        for (String name : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(name);
            if (section == null) continue;
            try {
                List<UUID> hosts = new ArrayList<>();
                for (String host : section.getStringList("hosts")) hosts.add(UUID.fromString(host));
                VoiceEvent event = createGroup(api, name, section.getString("password"),
                        UUID.fromString(section.getString("creator", "")), section.getString("created-by", "?"), hosts);
                event.playlist(section.getString("playlist"), section.getBoolean("shuffle", false));
                count++;
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipping broken event '" + name + "' in events.yml: " + e.getMessage());
            }
        }
        plugin.getLogger().info("Restored " + count + " events.");
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (VoiceEvent event : events.values()) {
            String path = "events." + event.name();
            yaml.set(path + ".password", event.password());
            yaml.set(path + ".creator", event.creator().toString());
            yaml.set(path + ".created-by", event.createdBy());
            List<String> hosts = new ArrayList<>();
            for (UUID host : event.hosts()) hosts.add(host.toString());
            yaml.set(path + ".hosts", hosts);
            yaml.set(path + ".playlist", event.playlistName());
            yaml.set(path + ".shuffle", event.shuffle());
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save events.yml", e);
        }
    }

    // ---------------------------------------------------------------
    // Creating / ending
    // ---------------------------------------------------------------

    /** Creates the event's group and joins the host to it. Returns null if voice chat isn't ready. */
    public VoiceEvent create(Player host, String name, String password) {
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        if (api == null) return null;
        VoiceEvent event = createGroup(api, name, password, host.getUniqueId(), host.getName(), List.of());
        save();
        join(host, event);
        return event;
    }

    private VoiceEvent createGroup(VoicechatServerApi api, String name, String password, UUID creator, String createdBy,
                                   List<UUID> hosts) {
        Group group = api.groupBuilder()
                .setName(name)
                .setPassword(password == null || password.isBlank() ? null : password)
                .setPersistent(true)
                .setType(Group.Type.NORMAL)
                .build();
        VoiceEvent event = new VoiceEvent(group.getId(), name, password, creator, createdBy, hosts);
        events.put(group.getId(), event);
        return event;
    }

    /** Ends the event for good: stops its music, removes everyone, deletes the group and forgets it. */
    public void end(VoiceEvent event) {
        removeGroup(event);
        events.remove(event.groupId());
        lastAutoplayStart.remove(event.name().toLowerCase(Locale.ROOT));
        save();
    }

    private void removeGroup(VoiceEvent event) {
        GroupPlayer music = plugin.musicManager().find(event.groupId());
        if (music != null) music.destroy();

        VoicechatServerApi api = plugin.voiceChat().serverApi();
        if (api == null) return;
        for (Player online : Bukkit.getOnlinePlayers()) {
            VoicechatConnection connection = api.getConnectionOf(online.getUniqueId());
            if (connection != null && connection.getGroup() != null && connection.getGroup().getId().equals(event.groupId())) {
                connection.setGroup(null);
            }
        }
        api.removeGroup(event.groupId());
    }

    /** Plugin disabling: removes the groups but keeps events.yml, so they come back on the next start. */
    public void shutdown() {
        for (VoiceEvent event : all()) removeGroup(event);
        events.clear();
    }

    /** Voice chat deleted the group by itself (e.g. an admin removed it): treat it as ended. */
    public void forget(UUID groupId) {
        if (events.remove(groupId) != null && plugin.isEnabled()) {
            Bukkit.getScheduler().runTask(plugin, this::save);
        }
    }

    /** Puts the player in the event's group (no password needed). False if they aren't connected to voice chat. */
    public boolean join(Player player, VoiceEvent event) {
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        if (api == null) return false;
        VoicechatConnection connection = api.getConnectionOf(player.getUniqueId());
        Group group = api.getGroup(event.groupId());
        if (connection == null || !connection.isConnected() || group == null) return false;
        connection.setGroup(group);
        return true;
    }

    // ---------------------------------------------------------------
    // Auto-play playlists
    // ---------------------------------------------------------------

    /** Sets (or clears, with null) the playlist the event loops, and restarts its music with it. */
    public void setPlaylist(VoiceEvent event, Playlist playlist, boolean shuffle) {
        event.playlist(playlist == null ? null : playlist.name(), shuffle);
        save();
        GroupPlayer music = plugin.musicManager().find(event.groupId());
        if (music != null && (playlist == null || music.isAutoplay())) music.destroy();
        lastAutoplayStart.remove(event.name().toLowerCase(Locale.ROOT));
        if (playlist != null) tick();
    }

    /**
     * Every 2 seconds: starts the music of playlist events that have listeners but nothing playing. (Pausing when
     * the group empties and resuming when someone joins is done by the player itself.)
     */
    public void tick() {
        long now = System.currentTimeMillis();
        for (VoiceEvent event : events.values()) {
            if (event.playlistName() == null) continue;
            if (plugin.musicManager().find(event.groupId()) != null) continue;
            if (members(event.groupId()) == 0) continue;
            Long last = lastAutoplayStart.get(event.name().toLowerCase(Locale.ROOT));
            if (last != null && now - last < RESTART_DELAY_MS) continue;
            startAutoplay(event);
            lastAutoplayStart.put(event.name().toLowerCase(Locale.ROOT), now);
        }
    }

    private void startAutoplay(VoiceEvent event) {
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        Playlist playlist = plugin.playlists().find(event.playlistName());
        Group group = api == null ? null : api.getGroup(event.groupId());
        if (group == null) return;
        if (playlist == null || playlist.size() == 0) {
            plugin.getLogger().warning("Event " + event.name() + "'s playlist '" + event.playlistName() + "' is missing or empty.");
            return;
        }

        GroupPlayer music = plugin.musicManager().getOrCreate(group);
        music.autoplay(() -> songs(event, playlist));
        music.broadcast(Messages.eventAutoplayStarted(event, playlist));
    }

    /** A fresh queue of the playlist (shuffled if set). Called again each time it finishes. */
    private List<QueueEntry> songs(VoiceEvent event, Playlist playlist) {
        List<SavedSong> songs = new ArrayList<>(playlist.songs());
        if (event.shuffle()) Collections.shuffle(songs);
        List<QueueEntry> entries = new ArrayList<>();
        for (SavedSong song : songs) entries.add(song.toEntry(event.name()));
        return entries;
    }

    /** Connected players in the group. Main thread. */
    public int members(UUID groupId) {
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        if (api == null) return 0;
        int count = 0;
        for (Player online : Bukkit.getOnlinePlayers()) {
            VoicechatConnection connection = api.getConnectionOf(online.getUniqueId());
            if (connection != null && connection.isConnected() && connection.getGroup() != null
                    && connection.getGroup().getId().equals(groupId)) count++;
        }
        return count;
    }

    // ---------------------------------------------------------------
    // Lookups / hosts
    // ---------------------------------------------------------------

    public VoiceEvent get(UUID groupId) {
        return groupId == null ? null : events.get(groupId);
    }

    public boolean isEvent(UUID groupId) {
        return get(groupId) != null;
    }

    /** By name, ignoring case. */
    public VoiceEvent find(String name) {
        for (VoiceEvent event : events.values()) {
            if (event.name().equalsIgnoreCase(name)) return event;
        }
        return null;
    }

    public List<VoiceEvent> all() {
        List<VoiceEvent> list = new ArrayList<>(events.values());
        list.sort(Comparator.comparing(event -> event.name().toLowerCase(Locale.ROOT)));
        return list;
    }

    /** Hosts and event managers may talk and control the music in an event. Main thread (permission check). */
    public boolean canHost(Player player, VoiceEvent event) {
        return event.isHost(player.getUniqueId()) || player.hasPermission(Permissions.EVENT_MANAGE);
    }

    public boolean addHost(VoiceEvent event, UUID player) {
        boolean added = event.addHost(player);
        if (added) save();
        return added;
    }

    public boolean removeHost(VoiceEvent event, UUID player) {
        boolean removed = event.removeHost(player);
        if (removed) save();
        return removed;
    }
}
