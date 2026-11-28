package me.sbpro.cybervoicechatmusic.audio;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackInfo;

import me.sbpro.cybervoicechatmusic.spotify.SpotifyTrack;

/**
 * One song in a group's queue. Normal entries already have their lavaplayer track; Spotify entries only know the
 * song details and are looked up (on SoundCloud/YouTube) just before they play.
 */
public final class QueueEntry {

    private final String title;
    private final String author;
    private final long length;
    private final String uri;
    private final String sourceName;
    private final String requester;
    private final SpotifyTrack spotify;

    private AudioTrack track;
    private CompletableFuture<AudioTrack> resolving;

    private QueueEntry(String title, String author, long length, String uri, String sourceName, String requester,
                       SpotifyTrack spotify, AudioTrack track) {
        this.title = title;
        this.author = author;
        this.length = length;
        this.uri = uri;
        this.sourceName = sourceName;
        this.requester = requester;
        this.spotify = spotify;
        this.track = track;
    }

    public static QueueEntry of(AudioTrack track, String requester) {
        AudioTrackInfo info = track.getInfo();
        String source = track.getSourceManager() == null ? "" : track.getSourceManager().getSourceName();
        return new QueueEntry(info.title, info.author, info.isStream ? -1 : info.length, info.uri,
                prettySource(source), requester, null, track);
    }

    public static QueueEntry spotify(SpotifyTrack spotify, String requester) {
        return new QueueEntry(spotify.title(), spotify.artistLine(), spotify.durationMs(), spotify.url(),
                "Spotify", requester, spotify, null);
    }

    /** A saved (playlist) song: only the link is known, it is loaded just before it plays. */
    public static QueueEntry link(String title, String author, long length, String uri, String sourceName, String requester) {
        return new QueueEntry(title, author, length, uri, sourceName, requester, null, null);
    }

    /** A fresh copy that can play again (for looping). Null if this entry never got a playable track. */
    public synchronized QueueEntry replay() {
        if (track == null) {
            return spotify == null && uri == null ? null
                    : new QueueEntry(title, author, length, uri, sourceName, requester, spotify, null);
        }
        return new QueueEntry(title, author, length, uri, sourceName, requester, spotify, track.makeClone());
    }

    /** The playable track, loading a saved link or looking a Spotify song up the first time. */
    public synchronized CompletableFuture<AudioTrack> resolve(TrackLoader loader) {
        if (track != null) {
            return CompletableFuture.completedFuture(track);
        }
        if (resolving == null) {
            CompletableFuture<AudioTrack> lookup = spotify != null
                    ? loader.resolveSpotify(spotify)
                    : loader.load(uri).thenApply(result -> {
                        if (result.first() == null) {
                            throw new IllegalStateException(result.error() != null ? result.error().getMessage() : "nothing found at " + uri);
                        }
                        return result.first();
                    });
            resolving = lookup.whenComplete((found, error) -> {
                if (found != null) {
                    synchronized (this) {
                        track = found;
                    }
                }
            });
        }
        return resolving;
    }

    private static String prettySource(String source) {
        return switch (source.toLowerCase(Locale.ROOT)) {
            case "youtube" -> "YouTube";
            case "soundcloud" -> "SoundCloud";
            case "bandcamp" -> "Bandcamp";
            case "twitch" -> "Twitch";
            case "vimeo" -> "Vimeo";
            case "http" -> "Link";
            case "" -> "Unknown";
            default -> Character.toUpperCase(source.charAt(0)) + source.substring(1);
        };
    }

    public String title() { return title; }
    public String author() { return author; }
    /** Milliseconds, or -1 for live streams / unknown. */
    public long length() { return length; }
    public String uri() { return uri; }
    public String sourceName() { return sourceName; }
    public String requester() { return requester; }
    public boolean isSpotify() { return spotify != null; }
    public SpotifyTrack spotifyTrack() { return spotify; }

    public synchronized AudioTrack track() {
        return track;
    }
}
