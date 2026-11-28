package me.sbpro.cybervoicechatmusic.events;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An event (disco, show, ...): a persistent voice chat group where only the hosts can talk and control the music.
 * Everyone else can join and listen. Optionally loops a playlist while anyone is in it. Saved in events.yml.
 */
public final class VoiceEvent {

    private final UUID groupId;
    private final String name;
    private final String password;
    private final UUID creator;
    private final String createdBy;
    /** Read from the voice chat thread. */
    private final Set<UUID> hosts = ConcurrentHashMap.newKeySet();

    private volatile String playlistName;
    private volatile boolean shuffle;

    VoiceEvent(UUID groupId, String name, String password, UUID creator, String createdBy, Collection<UUID> hosts) {
        this.groupId = groupId;
        this.name = name;
        this.password = password == null || password.isBlank() ? null : password;
        this.creator = creator;
        this.createdBy = createdBy;
        this.hosts.add(creator);
        this.hosts.addAll(hosts);
    }

    public UUID groupId() { return groupId; }
    public String name() { return name; }
    public boolean hasPassword() { return password != null; }
    String password() { return password; }
    UUID creator() { return creator; }
    public String createdBy() { return createdBy; }

    /** The playlist looped while people are here, or null. */
    public String playlistName() { return playlistName; }
    public boolean shuffle() { return shuffle; }

    void playlist(String playlistName, boolean shuffle) {
        this.playlistName = playlistName;
        this.shuffle = shuffle;
    }

    public boolean isHost(UUID player) {
        return hosts.contains(player);
    }

    public Set<UUID> hosts() {
        return Set.copyOf(hosts);
    }

    boolean addHost(UUID player) { return hosts.add(player); }

    boolean removeHost(UUID player) { return hosts.remove(player); }
}
