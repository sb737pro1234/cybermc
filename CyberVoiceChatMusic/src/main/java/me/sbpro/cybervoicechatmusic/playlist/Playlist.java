package me.sbpro.cybervoicechatmusic.playlist;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A named, saved list of songs owned by a player. Changed only through {@link PlaylistManager}. */
public final class Playlist {

    private final String id;
    private String name;
    private final UUID owner;
    private String ownerName;
    private final List<SavedSong> songs = new ArrayList<>();

    Playlist(String id, String name, UUID owner, String ownerName) {
        this.id = id;
        this.name = name;
        this.owner = owner;
        this.ownerName = ownerName;
    }

    public String id() { return id; }
    public String name() { return name; }
    public UUID owner() { return owner; }
    public String ownerName() { return ownerName; }

    public synchronized List<SavedSong> songs() {
        return List.copyOf(songs);
    }

    public synchronized int size() {
        return songs.size();
    }

    /** Total length in ms (unknown lengths count as 0). */
    public synchronized long totalLength() {
        long total = 0;
        for (SavedSong song : songs) total += Math.max(0, song.length());
        return total;
    }

    void name(String name) { this.name = name; }
    void ownerName(String ownerName) { this.ownerName = ownerName; }

    synchronized void add(SavedSong song) { songs.add(song); }

    synchronized boolean remove(SavedSong song) { return songs.remove(song); }

    synchronized void clearSongs() { songs.clear(); }
}
