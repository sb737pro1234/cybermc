package me.sbpro.cybervoicechatmusic.spotify;

import java.util.List;

/** Songs from an album, playlist or artist (top songs) link. */
public record SpotifyCollection(SpotifyLink.Type type, String name, List<SpotifyTrack> tracks) {

    public SpotifyCollection {
        tracks = List.copyOf(tracks);
    }
}
