package me.sbpro.cybervoicechatmusic.spotify;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import me.sbpro.cybervoicechatmusic.Settings;

/**
 * Reads song details from Spotify. Uses the official Web API when keys are set in config.yml, and falls back to
 * Spotify's public pages (track page, embed player, oEmbed) when they aren't or the API refuses. All methods block,
 * so call them off the main thread.
 */
public final class SpotifyClient {

    private static final String API = "https://api.spotify.com/v1/";
    private static final String TOKEN_URL = "https://accounts.spotify.com/api/token";
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    private final Settings settings;
    private final Logger logger;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private String token;
    private long tokenExpiry;

    public SpotifyClient(Settings settings, Logger logger) {
        this.settings = settings;
        this.logger = logger;
    }

    public boolean canSearch() {
        return settings.hasSpotifyCredentials();
    }

    // ---------------------------------------------------------------
    // Links
    // ---------------------------------------------------------------

    /** Parses a Spotify link, following spotify.link / spoti.fi share links. Null if it isn't one. */
    public SpotifyLink parseLink(String input) throws IOException {
        SpotifyLink link = SpotifyLink.find(input);
        if (link != null) {
            return link;
        }
        Matcher shortLink = SpotifyLink.SHORT_LINK.matcher(input);
        if (!shortLink.find()) {
            return null;
        }
        String url = shortLink.group();
        if (!url.startsWith("http")) url = "https://" + url;

        HttpResponse<String> response = send(request(url).GET().build());
        // Usually a redirect; sometimes an HTML page that links to the real URL
        link = SpotifyLink.find(response.uri().toString());
        return link != null ? link : SpotifyLink.find(response.body());
    }

    /** A single song. */
    public SpotifyTrack track(String id) throws IOException {
        List<String> errors = new ArrayList<>();
        if (settings.hasSpotifyCredentials()) {
            try {
                SpotifyTrack track = parseApiTrack(api("tracks/" + id), null);
                if (track != null) return track;
                errors.add("API: no track name");
            } catch (IOException e) {
                errors.add("API: " + e.getMessage());
                logger.log(Level.WARNING, "Spotify Web API lookup failed, trying the public pages instead: " + e.getMessage());
            }
        }

        try {
            SpotifyTrack track = trackFromEmbed(id);
            if (track != null) return track;
            errors.add("embed: no details");
        } catch (Exception e) {
            errors.add("embed: " + e.getMessage());
        }

        try {
            SpotifyTrack track = trackFromPage(id);
            if (track != null) return track;
            errors.add("track page: no details");
        } catch (Exception e) {
            errors.add("track page: " + e.getMessage());
        }

        try {
            SpotifyTrack track = trackFromOembed(id);
            if (track != null) return track;
            errors.add("oembed: no details");
        } catch (Exception e) {
            errors.add("oembed: " + e.getMessage());
        }

        throw new IOException("Could not read Spotify track " + id + " (" + String.join("; ", errors) + ")");
    }

    /** Songs from an album, playlist or artist link (artist = their top songs). */
    public SpotifyCollection collection(SpotifyLink link) throws IOException {
        int max = settings.spotifyMaxCollectionTracks();
        if (settings.hasSpotifyCredentials()) {
            try {
                SpotifyCollection collection = switch (link.type()) {
                    case ALBUM -> albumFromApi(link.id(), max);
                    case PLAYLIST -> playlistFromApi(link.id(), max);
                    case ARTIST -> artistFromApi(link.id(), max);
                    case TRACK -> throw new IllegalArgumentException("not a collection");
                };
                if (!collection.tracks().isEmpty()) return collection;
            } catch (IOException e) {
                logger.log(Level.WARNING, "Spotify Web API " + link.type().displayName() + " lookup failed, trying the "
                        + "embed page instead (it only lists the first ~100 songs): " + e.getMessage());
            }
        }
        return collectionFromEmbed(link, max);
    }

    /** Songs matching a name. Needs API keys. */
    public List<SpotifyTrack> search(String query) throws IOException {
        int limit = settings.spotifySearchResults();
        JsonObject result;
        try {
            result = api(searchUrl(query, limit));
        } catch (HttpStatusException e) {
            // Newer Spotify apps only allow up to 10 results per search
            if (e.status != 400 || limit <= 10) throw e;
            result = api(searchUrl(query, 10));
        }

        List<SpotifyTrack> tracks = new ArrayList<>();
        JsonObject paging = object(result, "tracks");
        if (paging != null) {
            for (JsonElement item : array(paging, "items")) {
                if (!item.isJsonObject()) continue;
                SpotifyTrack track = parseApiTrack(item.getAsJsonObject(), null);
                if (track != null) tracks.add(track);
            }
        }
        return tracks;
    }

    private static String searchUrl(String query, int limit) {
        return "search?type=track&limit=" + limit + "&q=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
    }

    // ---------------------------------------------------------------
    // Web API
    // ---------------------------------------------------------------

    private synchronized String accessToken() throws IOException {
        long now = System.currentTimeMillis();
        if (token != null && now < tokenExpiry) {
            return token;
        }
        String credentials = settings.spotifyClientId() + ":" + settings.spotifyClientSecret();
        HttpRequest request = request(TOKEN_URL)
                .header("Authorization", "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8)))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials"))
                .build();
        HttpResponse<String> response = send(request);
        if (response.statusCode() / 100 != 2) {
            throw new IOException("token request failed (HTTP " + response.statusCode() + "): " + response.body());
        }
        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
        token = string(json, "access_token");
        if (token == null) {
            throw new IOException("token response had no access_token");
        }
        long expiresIn = json.has("expires_in") ? json.get("expires_in").getAsLong() : 3600;
        tokenExpiry = now + Math.max(60, expiresIn - 60) * 1000;
        return token;
    }

    /** GET an API path ("tracks/abc") or a full "next" URL. */
    private JsonObject api(String pathOrUrl) throws IOException {
        String url = pathOrUrl.startsWith("http") ? pathOrUrl : API + pathOrUrl;
        HttpResponse<String> response = send(request(url).header("Authorization", "Bearer " + accessToken()).GET().build());
        if (response.statusCode() == 401) {
            synchronized (this) {
                token = null;
            }
        }
        if (response.statusCode() / 100 != 2) {
            throw new HttpStatusException(response.statusCode());
        }
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    private SpotifyCollection albumFromApi(String id, int max) throws IOException {
        JsonObject album = api("albums/" + id);
        String name = string(album, "name");
        List<SpotifyTrack> tracks = new ArrayList<>();
        JsonObject paging = object(album, "tracks");
        while (paging != null && tracks.size() < max) {
            for (JsonElement item : array(paging, "items")) {
                if (tracks.size() >= max) break;
                if (!item.isJsonObject()) continue;
                SpotifyTrack track = parseApiTrack(item.getAsJsonObject(), name);
                if (track != null) tracks.add(track);
            }
            String next = string(paging, "next");
            paging = next == null || tracks.size() >= max ? null : api(next);
        }
        return new SpotifyCollection(SpotifyLink.Type.ALBUM, name == null ? "Album" : name, tracks);
    }

    private SpotifyCollection playlistFromApi(String id, int max) throws IOException {
        JsonObject playlist = api("playlists/" + id);
        String name = string(playlist, "name");
        List<SpotifyTrack> tracks = new ArrayList<>();
        // Older API: "tracks" paging with items[].track; newer: "items" paging with items[].item
        JsonObject paging = object(playlist, "items") != null ? object(playlist, "items") : object(playlist, "tracks");
        while (paging != null && tracks.size() < max) {
            for (JsonElement element : array(paging, "items")) {
                if (tracks.size() >= max) break;
                if (!element.isJsonObject()) continue;
                JsonObject item = element.getAsJsonObject();
                JsonObject trackJson = object(item, "track") != null ? object(item, "track") : object(item, "item");
                // Skip podcast episodes and removed songs
                if (trackJson == null || (trackJson.has("type") && !"track".equals(string(trackJson, "type")))) continue;
                SpotifyTrack track = parseApiTrack(trackJson, null);
                if (track != null) tracks.add(track);
            }
            String next = string(paging, "next");
            paging = next == null || tracks.size() >= max ? null : api(next);
        }
        return new SpotifyCollection(SpotifyLink.Type.PLAYLIST, name == null ? "Playlist" : name, tracks);
    }

    private SpotifyCollection artistFromApi(String id, int max) throws IOException {
        String name = string(api("artists/" + id), "name");
        List<SpotifyTrack> tracks = new ArrayList<>();
        for (JsonElement item : array(api("artists/" + id + "/top-tracks?market=US"), "tracks")) {
            if (tracks.size() >= max) break;
            if (!item.isJsonObject()) continue;
            SpotifyTrack track = parseApiTrack(item.getAsJsonObject(), null);
            if (track != null) tracks.add(track);
        }
        return new SpotifyCollection(SpotifyLink.Type.ARTIST, name == null ? "Artist" : name, tracks);
    }

    private static SpotifyTrack parseApiTrack(JsonObject json, String albumName) {
        String title = string(json, "name");
        if (title == null) return null;

        List<String> artists = new ArrayList<>();
        for (JsonElement artist : array(json, "artists")) {
            if (artist.isJsonObject() && string(artist.getAsJsonObject(), "name") != null) {
                artists.add(string(artist.getAsJsonObject(), "name"));
            }
        }
        JsonObject album = object(json, "album");
        if (albumName == null && album != null) albumName = string(album, "name");
        JsonObject externalIds = object(json, "external_ids");
        long duration = json.has("duration_ms") && json.get("duration_ms").isJsonPrimitive() ? json.get("duration_ms").getAsLong() : 0;

        return new SpotifyTrack(string(json, "id"), title, artists, albumName, duration,
                externalIds == null ? null : string(externalIds, "isrc"));
    }

    // ---------------------------------------------------------------
    // Public pages (no keys needed)
    // ---------------------------------------------------------------

    /** The embed player's page data, which has the song list for albums/playlists/artists. */
    private JsonObject embedEntity(SpotifyLink.Type type, String id) throws IOException {
        Document page = Jsoup.parse(get("https://open.spotify.com/embed/" + type.path() + "/" + id));
        Element script = page.selectFirst("script#__NEXT_DATA__");
        if (script == null) return null;
        JsonElement data = JsonParser.parseString(script.data());

        // Normally at props.pageProps.state.data.entity; search for it if Spotify moves it
        JsonObject entity = data.isJsonObject() ? object(object(object(object(object(
                data.getAsJsonObject(), "props"), "pageProps"), "state"), "data"), "entity") : null;
        return entity != null ? entity : findEntity(data, 0);
    }

    private SpotifyTrack trackFromEmbed(String id) throws IOException {
        JsonObject entity = embedEntity(SpotifyLink.Type.TRACK, id);
        if (entity == null) return null;
        String title = string(entity, "name") != null ? string(entity, "name") : string(entity, "title");
        if (title == null) return null;

        List<String> artists = new ArrayList<>();
        for (JsonElement artist : array(entity, "artists")) {
            if (artist.isJsonObject() && string(artist.getAsJsonObject(), "name") != null) {
                artists.add(string(artist.getAsJsonObject(), "name"));
            }
        }
        if (artists.isEmpty() && string(entity, "subtitle") != null) {
            artists.addAll(splitArtists(string(entity, "subtitle")));
        }
        return new SpotifyTrack(id, title, artists, null, number(entity, "duration"), null);
    }

    private SpotifyCollection collectionFromEmbed(SpotifyLink link, int max) throws IOException {
        JsonObject entity = embedEntity(link.type(), link.id());
        if (entity == null) {
            throw new IOException("Spotify's embed page had no data for " + link.url());
        }
        String name = string(entity, "name") != null ? string(entity, "name") : string(entity, "title");
        List<SpotifyTrack> tracks = new ArrayList<>();
        for (JsonElement element : array(entity, "trackList")) {
            if (tracks.size() >= max) break;
            if (!element.isJsonObject()) continue;
            JsonObject item = element.getAsJsonObject();
            String title = string(item, "title");
            if (title == null) continue;
            if (item.has("isPlayable") && !item.get("isPlayable").getAsBoolean()) continue;

            String uri = string(item, "uri");
            String trackId = uri != null && uri.startsWith("spotify:track:") ? uri.substring("spotify:track:".length()) : null;
            String album = link.type() == SpotifyLink.Type.ALBUM ? name : null;
            tracks.add(new SpotifyTrack(trackId, title, splitArtists(string(item, "subtitle")), album, number(item, "duration"), null));
        }
        return new SpotifyCollection(link.type(), name == null ? "Spotify " + link.type().displayName() : name, tracks);
    }

    private SpotifyTrack trackFromPage(String id) throws IOException {
        Document page = Jsoup.parse(get("https://open.spotify.com/track/" + id));
        String title = meta(page, "og:title");
        if (title == null) return null;

        List<String> artists = new ArrayList<>();
        for (Element element : page.select("meta[name=music:musician_description]")) {
            artists.addAll(splitArtists(element.attr("content")));
        }
        if (artists.isEmpty()) {
            String description = meta(page, "og:description");
            if (description != null && description.contains("·")) {
                String artist = description.split("·")[0].trim();
                if (!artist.isEmpty()) artists.add(artist);
            }
        }
        if (artists.isEmpty()) {
            Matcher matcher = Pattern.compile(" by (.+?) \\| Spotify").matcher(page.title());
            if (matcher.find()) artists.add(matcher.group(1).trim());
        }

        long duration = 0;
        String seconds = meta(page, "music:duration");
        if (seconds != null) {
            try {
                duration = Long.parseLong(seconds) * 1000;
            } catch (NumberFormatException ignored) {
            }
        }
        return new SpotifyTrack(id, title, artists, null, duration, null);
    }

    private SpotifyTrack trackFromOembed(String id) throws IOException {
        String url = "https://open.spotify.com/oembed?url=" + URLEncoder.encode("https://open.spotify.com/track/" + id, StandardCharsets.UTF_8);
        String title = string(JsonParser.parseString(get(url)).getAsJsonObject(), "title");
        return title == null ? null : new SpotifyTrack(id, title, List.of(), null, 0, null);
    }

    /** The first JSON object that looks like the page's main item (has a name/title plus artists or a song list). */
    private static JsonObject findEntity(JsonElement element, int depth) {
        if (element == null || depth > 12) return null;
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            boolean named = string(object, "name") != null || string(object, "title") != null;
            if (named && (object.has("trackList") || object.has("artists") || "track".equals(string(object, "type")))) {
                return object;
            }
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                JsonObject found = findEntity(entry.getValue(), depth + 1);
                if (found != null) return found;
            }
        } else if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                JsonObject found = findEntity(child, depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private static List<String> splitArtists(String text) {
        List<String> artists = new ArrayList<>();
        if (text == null) return artists;
        for (String artist : text.replace(' ', ' ').split(",")) {
            if (!artist.isBlank()) artists.add(artist.trim());
        }
        return artists;
    }

    private static String meta(Document page, String key) {
        Element element = page.selectFirst("meta[property=" + key + "]");
        if (element == null) element = page.selectFirst("meta[name=" + key + "]");
        if (element == null) return null;
        String content = element.attr("content").trim();
        return content.isEmpty() ? null : content;
    }

    private static String string(JsonObject json, String key) {
        if (json == null || !json.has(key) || !json.get(key).isJsonPrimitive()) return null;
        String value = json.get(key).getAsString().trim();
        return value.isEmpty() ? null : value;
    }

    private static long number(JsonObject json, String key) {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) return 0;
        try {
            return json.get(key).getAsLong();
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static JsonObject object(JsonObject json, String key) {
        return json != null && json.has(key) && json.get(key).isJsonObject() ? json.getAsJsonObject(key) : null;
    }

    private static JsonArray array(JsonObject json, String key) {
        return json != null && json.has(key) && json.get(key).isJsonArray() ? json.getAsJsonArray(key) : new JsonArray();
    }

    private static HttpRequest.Builder request(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9");
    }

    private String get(String url) throws IOException {
        HttpResponse<String> response = send(request(url).GET().build());
        if (response.statusCode() / 100 != 2) {
            throw new HttpStatusException(response.statusCode());
        }
        return response.body();
    }

    private HttpResponse<String> send(HttpRequest request) throws IOException {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted", e);
        }
    }

    private static final class HttpStatusException extends IOException {
        private final int status;

        private HttpStatusException(int status) {
            super("HTTP " + status);
            this.status = status;
        }
    }
}
