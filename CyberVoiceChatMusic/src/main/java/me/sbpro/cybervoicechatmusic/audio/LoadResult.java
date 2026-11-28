package me.sbpro.cybervoicechatmusic.audio;

import java.util.List;

import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;

/** What lavaplayer found for a link or search. */
public record LoadResult(Type type, List<AudioTrack> tracks, String playlistName, FriendlyException error) {

    public enum Type { TRACK, PLAYLIST, SEARCH, NO_MATCHES, FAILED }

    public static LoadResult track(AudioTrack track) {
        return new LoadResult(Type.TRACK, List.of(track), null, null);
    }

    public static LoadResult playlist(List<AudioTrack> tracks, String name, boolean search) {
        if (tracks.isEmpty()) return noMatches();
        return new LoadResult(search ? Type.SEARCH : Type.PLAYLIST, List.copyOf(tracks), name, null);
    }

    public static LoadResult noMatches() {
        return new LoadResult(Type.NO_MATCHES, List.of(), null, null);
    }

    public static LoadResult failed(FriendlyException error) {
        return new LoadResult(Type.FAILED, List.of(), null, error);
    }

    public AudioTrack first() {
        return tracks.isEmpty() ? null : tracks.getFirst();
    }
}
