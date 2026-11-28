package me.sbpro.cybervoicechatmusic.spotify;

import java.util.List;
import java.util.regex.Pattern;

/**
 * A Spotify song's details.
 *
 * @param album      null when unknown
 * @param durationMs 0 when unknown
 * @param isrc       recording code, only known with API keys (null otherwise)
 */
public record SpotifyTrack(String id, String title, List<String> artists, String album, long durationMs, String isrc) {

    public SpotifyTrack {
        artists = List.copyOf(artists);
    }

    public String artistLine() {
        return artists.isEmpty() ? "Unknown artist" : String.join(", ", artists);
    }

    /** "(feat. X)", "[From Y]" and " - Remastered 2009" make searches worse; the main artist is already in the query. */
    private static final Pattern NOISE = Pattern.compile(
            "\\s*[(\\[](?:feat\\.?|ft\\.?|with|from)\\s[^)\\]]*[)\\]]|\\s+-\\s+[^-]*remaster(?:ed)?[^-]*$",
            Pattern.CASE_INSENSITIVE);

    /** What gets searched on SoundCloud/YouTube to find this song. */
    public String searchQuery() {
        String cleanTitle = NOISE.matcher(title).replaceAll("").trim();
        if (cleanTitle.isEmpty()) cleanTitle = title;
        return artists.isEmpty() ? cleanTitle : artists.getFirst() + " - " + cleanTitle;
    }

    public String url() {
        return id == null ? "https://open.spotify.com" : "https://open.spotify.com/track/" + id;
    }
}
