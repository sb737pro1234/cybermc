package me.sbpro.cybervoicechatmusic.music;

import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackInfo;

import me.sbpro.cybervoicechatmusic.audio.QueueEntry;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyTrack;

/** One result in the search menu: either a Spotify song or a SoundCloud/YouTube track. */
public record SearchResult(String title, String author, String album, long length, SpotifyTrack spotify, AudioTrack track) {

    public static SearchResult of(SpotifyTrack spotify) {
        return new SearchResult(spotify.title(), spotify.artistLine(), spotify.album(), spotify.durationMs(), spotify, null);
    }

    public static SearchResult of(AudioTrack track) {
        AudioTrackInfo info = track.getInfo();
        return new SearchResult(info.title, info.author, null, info.isStream ? -1 : info.length, null, track);
    }

    public boolean isSpotify() {
        return spotify != null;
    }

    /** A new queue entry (each click gets its own copy of the track). */
    public QueueEntry toEntry(String requester) {
        return spotify != null ? QueueEntry.spotify(spotify, requester) : QueueEntry.of(track.makeClone(), requester);
    }
}
