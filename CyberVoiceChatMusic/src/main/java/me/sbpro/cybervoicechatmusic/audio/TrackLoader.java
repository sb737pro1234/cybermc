package me.sbpro.cybervoicechatmusic.audio;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.sedmelluq.discord.lavaplayer.player.AudioLoadResultHandler;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.track.AudioPlaylist;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;

import me.sbpro.cybervoicechatmusic.Settings;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyTrack;

/** Loads links/searches with lavaplayer and finds playable versions of Spotify songs. */
public final class TrackLoader {

    /** A search result counts as the same song if its length is this close to Spotify's. */
    private static final long DURATION_TOLERANCE_MS = 8_000;
    /** How many search results to compare against the Spotify song. */
    private static final int CANDIDATES = 6;

    private final AudioPlayerManager manager;
    private final Settings settings;

    public TrackLoader(AudioPlayerManager manager, Settings settings) {
        this.manager = manager;
        this.settings = settings;
    }

    /**
     * Loads a link, "ytsearch:..." style search or anything else lavaplayer understands. A SoundCloud search that
     * errors is retried on YouTube Music (SoundCloud loading has been broken in lavaplayer 2.2.7).
     */
    public CompletableFuture<LoadResult> load(String identifier) {
        if (!identifier.startsWith("scsearch:")) {
            return loadRaw(identifier);
        }
        String query = identifier.substring("scsearch:".length());
        return loadRaw(identifier).thenCompose(result -> result.type() == LoadResult.Type.FAILED
                ? loadRaw("ytmsearch:" + query)
                : CompletableFuture.completedFuture(result));
    }

    private CompletableFuture<LoadResult> loadRaw(String identifier) {
        CompletableFuture<LoadResult> future = new CompletableFuture<>();
        manager.loadItem(identifier, new AudioLoadResultHandler() {
            @Override
            public void trackLoaded(AudioTrack track) {
                future.complete(LoadResult.track(track));
            }

            @Override
            public void playlistLoaded(AudioPlaylist playlist) {
                future.complete(LoadResult.playlist(playlist.getTracks(), playlist.getName(), playlist.isSearchResult()));
            }

            @Override
            public void noMatches() {
                future.complete(LoadResult.noMatches());
            }

            @Override
            public void loadFailed(FriendlyException exception) {
                future.complete(LoadResult.failed(exception));
            }
        });
        return future;
    }

    /**
     * Finds the Spotify song on the configured source. Tries the exact recording (ISRC) on YouTube first when
     * possible, then "artist - title", preferring the result whose length matches Spotify's.
     */
    public CompletableFuture<AudioTrack> resolveSpotify(SpotifyTrack song) {
        String prefix = settings.spotifyResolvePrefix();
        CompletableFuture<AudioTrack> isrcLookup;
        if (song.isrc() != null && settings.spotifyMatchIsrc() && prefix.startsWith("yt")) {
            isrcLookup = load("ytsearch:\"" + song.isrc() + "\"").thenApply(result -> pick(result, song, true));
        } else {
            isrcLookup = CompletableFuture.completedFuture(null);
        }

        return isrcLookup.thenCompose(found -> found != null
                ? CompletableFuture.completedFuture(found)
                : load(prefix + song.searchQuery()).thenApply(result -> {
                    AudioTrack track = pick(result, song, false);
                    if (track == null) {
                        throw new IllegalStateException(result.error() != null
                                ? result.error().getMessage()
                                : "no matches for " + song.searchQuery());
                    }
                    return track;
                }));
    }

    /** Best match from a search, or null. {@code strict}: only accept a result with a matching length. */
    private static AudioTrack pick(LoadResult result, SpotifyTrack song, boolean strict) {
        List<AudioTrack> tracks = result.tracks();
        if (tracks.isEmpty()) {
            return null;
        }
        if (song.durationMs() <= 0) {
            return strict ? null : tracks.getFirst();
        }

        AudioTrack best = null;
        long bestDiff = Long.MAX_VALUE;
        for (AudioTrack track : tracks.subList(0, Math.min(CANDIDATES, tracks.size()))) {
            if (track.getInfo().isStream) continue;
            long diff = Math.abs(track.getDuration() - song.durationMs());
            if (diff < bestDiff) {
                best = track;
                bestDiff = diff;
            }
        }
        if (best != null && bestDiff <= DURATION_TOLERANCE_MS) {
            return best;
        }
        return strict ? null : tracks.getFirst();
    }
}
