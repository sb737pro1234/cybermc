package me.sbpro.cybervoicechatmusic.audio;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.logging.Level;

import com.sedmelluq.discord.lavaplayer.filter.equalizer.EqualizerFactory;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.playback.MutableAudioFrame;

import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.voicechat.VoiceChatHook;

/**
 * Music for one voice chat group: the queue, the lavaplayer player and one static audio channel per group member.
 * Destroys itself when the queue runs out or the group is empty.
 */
public final class GroupPlayer {

    /** Equalizer gains per band at 100% bass boost. */
    private static final float[] BASS_BOOST = {0.2F, 0.15F, 0.1F, 0.05F, 0.0F, -0.05F, -0.1F, -0.1F, -0.1F, -0.1F,
            -0.1F, -0.1F, -0.1F, -0.1F, -0.1F};

    private final CyberVoiceChatMusic plugin;
    private final MusicManager manager;
    private final Group group;
    private final AudioPlayer player;
    private final GroupSettings settings;
    private final EqualizerFactory equalizer = new EqualizerFactory();
    private final MutableAudioFrame frame = new MutableAudioFrame();
    private final Map<UUID, StaticAudioChannel> channels = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler;

    // Guarded by this
    private final Deque<QueueEntry> queue = new ArrayDeque<>();
    private QueueEntry current;
    private boolean starting;
    private boolean destroyed;
    /** Auto-play (playlist events): refills the queue when it runs out. Null for normal music. */
    private Supplier<List<QueueEntry>> refill;
    /** Whether any song started since the last refill (stops refilling a playlist where nothing plays). */
    private boolean playedSinceRefill;

    /** Paused by us because the group emptied (not by a host), so it resumes when someone joins. */
    private volatile boolean autoPaused;

    private ScheduledFuture<?> frameTask;
    private ScheduledFuture<?> memberTask;

    GroupPlayer(CyberVoiceChatMusic plugin, MusicManager manager, Group group, AudioPlayer player, GroupSettings settings) {
        this.plugin = plugin;
        this.manager = manager;
        this.group = group;
        this.player = player;
        this.settings = settings;

        this.scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "CyberMusic-" + group.getName());
            thread.setDaemon(true);
            thread.setUncaughtExceptionHandler((t, e) -> plugin.getLogger().log(Level.SEVERE, "Uncaught exception in " + t.getName(), e));
            return thread;
        });

        frame.setBuffer(ByteBuffer.allocate(1024));
        player.setFilterFactory(equalizer);
        player.setFrameBufferDuration(500);
        player.addListener(new TrackScheduler(this));
        applyVolume();
        applyBassBoost();

        memberTask = scheduler.scheduleAtFixedRate(this::trackMembers, 0, 250, TimeUnit.MILLISECONDS);
        frameTask = scheduler.scheduleAtFixedRate(this::sendFrame, 500, 20, TimeUnit.MILLISECONDS);
    }

    // ---------------------------------------------------------------
    // Audio
    // ---------------------------------------------------------------

    private void sendFrame() {
        if (player.isPaused() || player.getPlayingTrack() == null) {
            return;
        }
        if (player.provide(frame)) {
            byte[] data = frame.getData();
            for (StaticAudioChannel channel : channels.values()) {
                channel.send(data);
            }
        }
    }

    /**
     * Keeps one audio channel per connected group member. Once nobody is left, normal music stops; auto-play music
     * pauses instead and resumes when someone joins.
     */
    private void trackMembers() {
        VoicechatServerApi api = plugin.voiceChat().serverApi();
        if (api == null) {
            return;
        }
        Set<UUID> members = new HashSet<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            VoicechatConnection connection = api.getConnectionOf(online.getUniqueId());
            if (connection == null || !connection.isConnected()) continue;
            Group playerGroup = connection.getGroup();
            if (playerGroup == null || !playerGroup.getId().equals(group.getId())) continue;

            members.add(online.getUniqueId());
            channels.computeIfAbsent(online.getUniqueId(), uuid -> {
                StaticAudioChannel channel = api.createStaticAudioChannel(UUID.randomUUID(), api.fromServerLevel(online.getWorld()), connection);
                if (channel != null) {
                    channel.setCategory(VoiceChatHook.MUSIC_CATEGORY);
                }
                return channel;
            });
        }
        channels.keySet().retainAll(members);

        // Groups that stay around when empty (events, auto-play) keep their music paused for when someone comes back.
        // Normal groups are deleted by voice chat once empty, so their music stops.
        boolean keep;
        synchronized (this) {
            keep = refill != null || group.isPersistent() || plugin.events().isEvent(group.getId());
        }
        if (members.isEmpty()) {
            if (keep) {
                if (!player.isPaused()) {
                    player.setPaused(true);
                    autoPaused = true;
                    plugin.debug("Voice chat group " + group.getName() + " is empty, pausing its music.");
                }
                return;
            }
            plugin.debug("Voice chat group " + group.getName() + " is empty, stopping its music.");
            destroy();
        } else if (autoPaused) {
            autoPaused = false;
            player.setPaused(false);
            plugin.debug("Someone joined " + group.getName() + ", resuming its music.");
        }
    }

    /**
     * Turns on auto-play: {@code refill} gives the songs to play (e.g. a playlist), and is asked again whenever the
     * queue runs out, so it loops forever and picks up playlist changes. Starts playing straight away.
     */
    public void autoplay(Supplier<List<QueueEntry>> refill) {
        List<QueueEntry> songs = refill.get();
        synchronized (this) {
            this.refill = refill;
            playedSinceRefill = false;
        }
        enqueue(songs, false);
    }

    public synchronized boolean isAutoplay() {
        return refill != null;
    }

    /** One short console line per failed song (the libraries' own details only show with debug on). */
    void logFailure(String title, String reason) {
        plugin.getLogger().warning("Couldn't play \"" + title + "\": " + reason
                + (plugin.settings().debug() ? "" : " (set debug: true in config.yml for details)"));
    }

    synchronized void markPlayed() {
        playedSinceRefill = true;
    }

    // ---------------------------------------------------------------
    // Queue
    // ---------------------------------------------------------------

    /** Adds songs to the end of the queue (or the front with {@code next}), starting playback if idle. */
    public synchronized void enqueue(List<QueueEntry> entries, boolean next) {
        if (destroyed || entries.isEmpty()) {
            return;
        }
        List<QueueEntry> toAdd = new ArrayList<>(entries);
        if (current == null && !starting) {
            start(toAdd.removeFirst());
        }
        if (next) {
            for (int i = toAdd.size() - 1; i >= 0; i--) {
                queue.addFirst(toAdd.get(i));
            }
        } else {
            queue.addAll(toAdd);
        }
    }

    /** Plays the next song (or replays the current one when looping it). {@code skipLoop}: ignore song looping. */
    synchronized void advance(boolean skipLoop) {
        if (destroyed) {
            return;
        }
        QueueEntry finished = current;
        current = null;

        QueueEntry next = null;
        LoopMode loop = settings.loop;
        if (finished != null && !skipLoop && loop == LoopMode.TRACK) {
            next = finished.replay();
        }
        if (next == null) {
            if (finished != null && loop == LoopMode.QUEUE && !skipLoop) {
                QueueEntry again = finished.replay();
                if (again != null) queue.addLast(again);
            }
            next = queue.pollFirst();
        }

        // Auto-play: start the playlist again (fresh copy, so playlist edits show up)
        if (next == null && refill != null && !starting) {
            if (!playedSinceRefill) {
                plugin.getLogger().warning("No song in " + group.getName() + "'s playlist could be played, stopping auto-play for now.");
                destroy();
                return;
            }
            List<QueueEntry> songs = refill.get();
            playedSinceRefill = false;
            if (!songs.isEmpty()) {
                next = songs.getFirst();
                queue.addAll(songs.subList(1, songs.size()));
            }
        }

        if (next == null) {
            if (!starting) {
                broadcast(Messages.QUEUE_FINISHED);
                destroy();
            }
            return;
        }
        start(next);
    }

    /** Looks the entry up if needed (off the lavaplayer thread), then plays it. Caller holds the lock. */
    private void start(QueueEntry entry) {
        starting = true;
        manager.workers().execute(() -> begin(entry));
    }

    private void begin(QueueEntry entry) {
        AudioTrack track;
        try {
            track = entry.resolve(manager.loader()).get(30, TimeUnit.SECONDS);
        } catch (Exception e) {
            plugin.debug("Could not find a playable version of " + entry.title() + ": " + e.getMessage());
            broadcast(Messages.couldNotFind(entry));
            synchronized (this) {
                starting = false;
            }
            advance(true);
            return;
        }

        synchronized (this) {
            starting = false;
            if (destroyed) {
                return;
            }
            current = entry;
        }
        track.setUserData(entry);
        player.startTrack(track, false);
    }

    /** Starts looking up the next Spotify song early, so there's no gap. */
    void prefetchNext() {
        QueueEntry next;
        synchronized (this) {
            next = queue.peekFirst();
        }
        if (next != null && next.track() == null) {
            next.resolve(manager.loader());
        }
    }

    public void skip() {
        player.stopTrack();
        advance(true);
    }

    /** Drops every queued song before {@code entry}, then skips to it. False if it isn't queued any more. */
    public boolean skipTo(QueueEntry entry) {
        synchronized (this) {
            if (!queue.contains(entry)) return false;
            while (!queue.isEmpty() && queue.peekFirst() != entry) {
                queue.pollFirst();
            }
        }
        skip();
        return true;
    }

    /** Stops the music and throws the queue away. */
    public void stop() {
        destroy();
    }

    public synchronized boolean remove(QueueEntry entry) {
        return queue.remove(entry);
    }

    public synchronized boolean moveToFront(QueueEntry entry) {
        if (!queue.remove(entry)) return false;
        queue.addFirst(entry);
        return true;
    }

    public synchronized int shuffle() {
        List<QueueEntry> list = new ArrayList<>(queue);
        Collections.shuffle(list);
        queue.clear();
        queue.addAll(list);
        return list.size();
    }

    public synchronized int clearQueue() {
        int size = queue.size();
        queue.clear();
        return size;
    }

    public synchronized List<QueueEntry> queue() {
        return List.copyOf(queue);
    }

    public synchronized int queueSize() {
        return queue.size();
    }

    public synchronized QueueEntry current() {
        return current;
    }

    /** True while a song is playing or being looked up. */
    public synchronized boolean busy() {
        return current != null || starting;
    }

    // ---------------------------------------------------------------
    // Playback controls
    // ---------------------------------------------------------------

    public boolean isPaused() {
        return player.isPaused();
    }

    public void setPaused(boolean paused) {
        player.setPaused(paused);
    }

    /** Position of the current song in ms, or 0. */
    public long position() {
        AudioTrack track = player.getPlayingTrack();
        return track == null ? 0 : track.getPosition();
    }

    /** False if nothing is playing or the song can't seek (live streams). */
    public boolean seek(long positionMs) {
        AudioTrack track = player.getPlayingTrack();
        if (track == null || !track.isSeekable()) {
            return false;
        }
        track.setPosition(Math.clamp(positionMs, 0, Math.max(0, track.getDuration() - 1000)));
        return true;
    }

    public void applyVolume() {
        player.setVolume(settings.volume);
    }

    public void applyBassBoost() {
        float multiplier = settings.bassBoost / 100F;
        for (int band = 0; band < BASS_BOOST.length; band++) {
            equalizer.setGain(band, BASS_BOOST[band] * multiplier);
        }
    }

    public GroupSettings settings() {
        return settings;
    }

    // ---------------------------------------------------------------
    // Members / lifecycle
    // ---------------------------------------------------------------

    /** Sends a message to every connected member of the group. */
    public void broadcast(Component message) {
        if (!plugin.isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            VoicechatServerApi api = plugin.voiceChat().serverApi();
            if (api == null) return;
            for (Player online : Bukkit.getOnlinePlayers()) {
                VoicechatConnection connection = api.getConnectionOf(online.getUniqueId());
                if (connection != null && connection.isConnected() && connection.getGroup() != null
                        && connection.getGroup().getId().equals(group.getId())) {
                    online.sendMessage(message);
                }
            }
        });
    }

    public void destroy() {
        synchronized (this) {
            if (destroyed) return;
            destroyed = true;
            queue.clear();
            current = null;
        }
        if (frameTask != null) frameTask.cancel(false);
        if (memberTask != null) memberTask.cancel(false);
        player.destroy();
        manager.remove(this);
        scheduler.shutdown();
    }

    public synchronized boolean destroyed() {
        return destroyed;
    }

    public UUID groupId() {
        return group.getId();
    }

    public Group group() {
        return group;
    }
}
