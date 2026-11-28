package me.sbpro.cybervoicechatmusic.playlist;

import java.util.List;

import me.sbpro.cybervoicechatmusic.audio.QueueEntry;
import me.sbpro.cybervoicechatmusic.music.SearchResult;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyTrack;

/**
 * A song stored in a playlist. Spotify songs keep their Spotify details (found on YouTube when played);
 * everything else keeps its link.
 *
 * @param length  ms, or -1 for streams / unknown
 * @param spotify null unless it's a Spotify song
 */
public record SavedSong(String title, String author, long length, String sourceName, String uri, SpotifyTrack spotify) {

    public static SavedSong of(QueueEntry entry) {
        return new SavedSong(entry.title(), entry.author(), entry.length(), entry.sourceName(), entry.uri(), entry.spotifyTrack());
    }

    public static SavedSong of(SpotifyTrack track) {
        return new SavedSong(track.title(), track.artistLine(), track.durationMs(), "Spotify", track.url(), track);
    }

    public static SavedSong of(SearchResult result) {
        if (result.isSpotify()) return of(result.spotify());
        return of(QueueEntry.of(result.track(), ""));
    }

    public boolean isSpotify() {
        return spotify != null;
    }

    /** A queue entry that loads this song just before it plays. */
    public QueueEntry toEntry(String requester) {
        return spotify != null
                ? QueueEntry.spotify(spotify, requester)
                : QueueEntry.link(title, author, length, uri, sourceName, requester);
    }

    /** Can this be played again later? (needs a link or Spotify details) */
    public boolean playable() {
        return spotify != null || (uri != null && !uri.isBlank());
    }

    static SavedSong spotify(String id, String title, List<String> artists, String album, long duration, String isrc) {
        return of(new SpotifyTrack(id, title, artists, album, duration, isrc));
    }
}
