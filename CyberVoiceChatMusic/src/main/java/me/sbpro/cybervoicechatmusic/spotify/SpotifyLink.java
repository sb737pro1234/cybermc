package me.sbpro.cybervoicechatmusic.spotify;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A parsed open.spotify.com link or spotify: URI. */
public record SpotifyLink(Type type, String id) {

    public enum Type {
        TRACK("song"),
        ALBUM("album"),
        PLAYLIST("playlist"),
        ARTIST("artist");

        private final String displayName;

        Type(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() {
            return displayName;
        }

        public String path() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final Pattern LINK = Pattern.compile(
            "open\\.spotify\\.com/(?:intl-[A-Za-z-]+/)?(?:embed/)?(track|album|playlist|artist)/([A-Za-z0-9]{22})"
                    + "|spotify:(track|album|playlist|artist):([A-Za-z0-9]{22})");

    /** spotify.link / spoti.fi share links, which redirect to a normal link. */
    static final Pattern SHORT_LINK = Pattern.compile("(?:https?://)?(?:spotify\\.link|spoti\\.fi)/[A-Za-z0-9_-]+");

    /** Finds a normal Spotify link anywhere in the text, or null. */
    public static SpotifyLink find(String text) {
        if (text == null) return null;
        Matcher matcher = LINK.matcher(text);
        if (!matcher.find()) return null;
        String type = matcher.group(1) != null ? matcher.group(1) : matcher.group(3);
        String id = matcher.group(2) != null ? matcher.group(2) : matcher.group(4);
        return new SpotifyLink(Type.valueOf(type.toUpperCase(Locale.ROOT)), id);
    }

    /** True for any Spotify link or share link. */
    public static boolean isSpotify(String text) {
        return find(text) != null || (text != null && SHORT_LINK.matcher(text).find());
    }

    public String url() {
        return "https://open.spotify.com/" + type.path() + "/" + id;
    }
}
