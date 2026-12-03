package me.sbpro.cybervoicechatmusic;

import java.util.ArrayList;
import java.util.List;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import me.sbpro.cybervoicechatmusic.audio.GroupSettings;
import me.sbpro.cybervoicechatmusic.audio.LoopMode;
import me.sbpro.cybervoicechatmusic.audio.QueueEntry;
import me.sbpro.cybervoicechatmusic.events.VoiceEvent;
import me.sbpro.cybervoicechatmusic.music.SearchResult;
import me.sbpro.cybervoicechatmusic.playlist.Playlist;
import me.sbpro.cybervoicechatmusic.playlist.SavedSong;
import me.sbpro.cybervoicechatmusic.util.Durations;

public final class Messages {

    private Messages() {}

    public static final TextColor CUSTOM = TextColor.color(0x00AAFF);
    public static final TextColor SPOTIFY = TextColor.color(0x1DB954);

    public static final Component PREFIX = Component.text()
            .append(Component.text("MUSIC", CUSTOM, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .build();

    // Standard errors (unprefixed)
    public static final Component PLAYER_ONLY = Component.text(
            "You must be a player to use this command.",
            NamedTextColor.RED
    );

    public static final Component NO_PERMISSION = Component.text(
            "You do not have permission to use this command.",
            NamedTextColor.RED
    );

    private static Component info(String text) {
        return PREFIX.append(Component.text(text, NamedTextColor.WHITE));
    }

    private static Component error(String text) {
        return PREFIX.append(Component.text(text, NamedTextColor.RED));
    }

    private static Component value(Object value) {
        return Component.text(String.valueOf(value), CUSTOM);
    }

    private static Component white(String text) {
        return Component.text(text, NamedTextColor.WHITE);
    }

    /** "<actor> <action>" broadcast to the group. */
    private static Component action(String actor, String action) {
        return PREFIX.append(value(actor)).append(white(" " + action));
    }

    public static Component usage(String usage) {
        return Component.text("Usage: " + usage, NamedTextColor.RED);
    }

    // ---------------------------------------------------------------
    // Sounds
    // ---------------------------------------------------------------

    public static final Sound SOUND_CLICK = Sound.sound(Key.key("ui.button.click"), Sound.Source.MASTER, 0.6F, 1.2F);
    public static final Sound SOUND_DENY = Sound.sound(Key.key("entity.villager.no"), Sound.Source.MASTER, 1F, 1F);

    // ---------------------------------------------------------------
    // Songs
    // ---------------------------------------------------------------

    /** "Title by Artist [3:07]"; the title opens the song's page and the source shows on hover. */
    public static Component song(QueueEntry entry, boolean withLength) {
        TextColor titleColor = entry.isSpotify() ? SPOTIFY : CUSTOM;
        Component title = Component.text(entry.title(), titleColor)
                .hoverEvent(HoverEvent.showText(Component.text("From " + entry.sourceName() + " - click to open", NamedTextColor.GRAY)));
        if (entry.uri() != null && entry.uri().startsWith("http")) {
            title = title.clickEvent(ClickEvent.openUrl(entry.uri()));
        }
        Component line = title.append(white(" by ")).append(value(entry.author()));
        if (withLength) {
            line = line.append(Component.text(" [" + Durations.format(entry.length()) + "]", NamedTextColor.GRAY));
        }
        return line;
    }

    // ---------------------------------------------------------------
    // /music help
    // ---------------------------------------------------------------

    public static Component help(boolean admin) {
        TextComponent.Builder builder = Component.text()
                .append(PREFIX).append(white("Commands:"));
        helpLine(builder, "/music", "open the music menu");
        helpLine(builder, "/music play <song|link>", "play a song name or a Spotify / YouTube / SoundCloud link");
        helpLine(builder, "/music playnext <song|link>", "same, but put it next in the queue");
        helpLine(builder, "/music search <song>", "pick from search results");
        helpLine(builder, "/music spotify <song>", "search Spotify");
        helpLine(builder, "/music skip | skipto <#>", "skip songs");
        helpLine(builder, "/music pause | resume | stop", "control playback");
        helpLine(builder, "/music queue | playing", "see what's queued / playing");
        helpLine(builder, "/music volume <%> | bassboost <%>", "change the sound");
        helpLine(builder, "/music loop [off|song|queue] | shuffle", "loop and shuffle");
        helpLine(builder, "/music remove <#> | clear | seek <m:ss>", "edit the queue");
        helpLine(builder, "/music playlist", "browse playlists (also: list, play, shuffle, view)");
        helpLine(builder, "/music playlist create|delete|rename <name>", "manage your playlists");
        helpLine(builder, "/music playlist add <name> [song|link]", "save a song (none = the one playing)");
        helpLine(builder, "/music playlist remove <name> <#> | clear <name>", "remove songs");
        helpLine(builder, "/music event", "events: join to hear the music and host (also: list, join, leave)");
        helpLine(builder, "/music event create <name> [password] | end [event]", "start/end an event (staff)");
        helpLine(builder, "/music event host|unhost <player> [event]", "add/remove event hosts");
        helpLine(builder, "/music event playlist <event> <playlist|none> [shuffle]", "loop a playlist in an event");
        helpLine(builder, "/music kill", "force-stop broken music");
        if (admin) {
            helpLine(builder, "/music reload | reregister", "reload config / reconnect to voice chat");
        }
        return builder.build();
    }

    private static void helpLine(TextComponent.Builder builder, String command, String description) {
        // Clicking fills in "/music <subcommand> "
        String[] words = command.split(" ");
        String suggestion = words.length > 1 ? words[0] + " " + words[1] + " " : command;
        builder.append(Component.newline())
                .append(Component.text(" " + command, CUSTOM).clickEvent(ClickEvent.suggestCommand(suggestion)))
                .append(Component.text(" - " + description, NamedTextColor.GRAY));
    }

    public static final Component PLAY_USAGE = usage("/music play <song name|link>");
    public static final Component SEARCH_USAGE = usage("/music search <song name>");
    public static final Component INVALID_NUMBER = error("That isn't a valid number.");
    public static final Component INVALID_TIME = error("That isn't a valid time. Use seconds or m:ss, like 1:30.");

    public static Component invalidRange(int min, int max) {
        return error("Pick a number from " + min + " to " + max + ".");
    }

    // ---------------------------------------------------------------
    // Voice chat checks
    // ---------------------------------------------------------------

    public static final Component VOICECHAT_NOT_READY = error("Voice chat hasn't started yet. Please try again in a moment.");
    public static final Component NOT_CONNECTED = error("You are not connected to voice chat.");
    public static final Component NOT_IN_GROUP = error("Join a voice chat group first - music plays to everyone in your group.");
    public static final Component NOTHING_PLAYING = error("Nothing is playing in your group.");

    // ---------------------------------------------------------------
    // Loading / queueing
    // ---------------------------------------------------------------

    public static final Component LOADING = info("Loading...");
    public static final Component LOADING_SPOTIFY = PREFIX.append(white("Reading the "))
            .append(Component.text("Spotify", SPOTIFY)).append(white(" link..."));
    public static final Component NO_MATCHES = error("No songs found.");
    public static final Component SPOTIFY_BAD_LINK = error("That Spotify link doesn't point to a song, album, playlist or artist.");
    public static final Component SPOTIFY_EMPTY = error("That Spotify link has no playable songs.");
    public static final Component SPOTIFY_FAILED = error("Couldn't read that Spotify link. Check the server console for details.");

    public static Component loadFailed(String reason) {
        return error(reason == null
                ? "That failed to load. Check the server console for details."
                : "That failed to load: " + reason);
    }

    public static Component queueFull(int max) {
        return error("The queue is full (" + max + " songs).");
    }

    public static Component queueTrimmed(int skipped, int max) {
        return error(skipped + " songs weren't added because the queue is limited to " + max + ".");
    }

    public static Component queued(String actor, QueueEntry entry, boolean next) {
        return action(actor, next ? "put next: " : "queued ").append(song(entry, true));
    }

    public static Component queuedMany(String actor, int count, String collection, boolean next) {
        Component message = action(actor, (next ? "put next " : "queued ")).append(value(count))
                .append(white(count == 1 ? " song" : " songs"));
        if (collection != null) {
            message = message.append(white(" from ")).append(value(collection));
        }
        return message.append(white("."));
    }

    public static Component nowPlaying(QueueEntry entry) {
        return PREFIX.append(white("Now playing: ")).append(song(entry, true))
                .append(Component.text(" (" + entry.requester() + ")", NamedTextColor.GRAY));
    }

    public static final Component QUEUE_FINISHED = info("The queue has finished.");
    public static final Component TRACK_STUCK = error("The song got stuck, skipping it.");

    public static Component couldNotFind(QueueEntry entry) {
        return error("Couldn't find a playable version of ").append(song(entry, false)).append(Component.text(", skipping it.", NamedTextColor.RED));
    }

    public static Component trackFailed(String title, String reason) {
        return error("Failed to play " + title + (reason == null ? " (internal error, see console)." : ": " + reason));
    }

    // ---------------------------------------------------------------
    // Searching
    // ---------------------------------------------------------------

    public static Component searching(String query, String provider) {
        return PREFIX.append(white("Searching ")).append(Component.text(provider, provider.equals("Spotify") ? SPOTIFY : CUSTOM))
                .append(white(" for ")).append(value(query)).append(white("..."));
    }

    public static final Component SPOTIFY_SEARCH_NEEDS_KEYS = error("Searching Spotify needs API keys in config.yml, "
            + "searching the default site instead. (Spotify links still work without them.)");
    public static final Component SPOTIFY_SEARCH_FAILED = error("Spotify search failed. Check the server console for details.");

    // ---------------------------------------------------------------
    // Controls
    // ---------------------------------------------------------------

    public static final Component ALREADY_PAUSED = error("The music is already paused.");
    public static final Component NOT_PAUSED = error("The music isn't paused.");
    public static final Component NOT_IN_QUEUE = error("That song isn't in the queue any more.");
    public static final Component QUEUE_EMPTY = error("The queue is empty.");
    public static final Component QUEUE_TOO_SMALL = error("There aren't enough songs in the queue to shuffle.");
    public static final Component NOT_SEEKABLE = error("You can't seek in this song.");

    public static Component paused(String actor) {
        return action(actor, "paused the music.");
    }

    public static Component resumed(String actor) {
        return action(actor, "resumed the music.");
    }

    public static Component skipped(String actor, QueueEntry entry) {
        return entry == null ? action(actor, "skipped the song.") : action(actor, "skipped ").append(song(entry, false));
    }

    public static Component skippedTo(String actor, QueueEntry entry) {
        return action(actor, "skipped to ").append(song(entry, false));
    }

    public static Component stopped(String actor) {
        return action(actor, "stopped the music and cleared the queue.");
    }

    public static Component volumeSet(String actor, int volume) {
        return action(actor, "set the volume to ").append(value(volume + "%")).append(white("."));
    }

    public static Component bassBoostSet(String actor, int percent) {
        return action(actor, "set the bass boost to ").append(value(percent + "%")).append(white("."));
    }

    public static Component loopSet(String actor, LoopMode mode) {
        return action(actor, "set looping to ").append(value(mode.displayName())).append(white("."));
    }

    public static Component shuffled(String actor, int count) {
        return action(actor, "shuffled ").append(value(count)).append(white(" songs."));
    }

    public static Component cleared(String actor, int count) {
        return action(actor, "cleared ").append(value(count)).append(white(" songs from the queue."));
    }

    public static Component removed(String actor, QueueEntry entry) {
        return action(actor, "removed ").append(song(entry, false)).append(white(" from the queue."));
    }

    public static Component movedNext(String actor, QueueEntry entry) {
        return action(actor, "moved ").append(song(entry, false)).append(white(" to play next."));
    }

    public static Component seeked(String actor, long position) {
        return action(actor, "jumped to ").append(value(Durations.format(position))).append(white("."));
    }

    public static final Component KILL_CONFIRM = error("Only use this when the music is completely broken - it force-stops "
            + "the player and members may hear a short glitch. Run the command again to confirm.");

    public static Component killed(String actor) {
        return action(actor, "force-stopped the music.");
    }

    public static Component nowPlayingDetails(QueueEntry entry, long position, boolean paused, GroupSettings settings, int queued) {
        return PREFIX.append(white(paused ? "Paused: " : "Now playing: ")).append(song(entry, false))
                .append(Component.newline())
                .append(progressBar(position, entry.length())).append(Component.text(" " + time(position, entry.length()), NamedTextColor.GRAY))
                .append(Component.newline())
                .append(Component.text("Volume ", NamedTextColor.GRAY)).append(value(settings.volume + "%"))
                .append(Component.text(" • Bass ", NamedTextColor.GRAY)).append(value(settings.bassBoost + "%"))
                .append(Component.text(" • Loop ", NamedTextColor.GRAY)).append(value(settings.loop.displayName()))
                .append(Component.text(" • Queue ", NamedTextColor.GRAY)).append(value(queued))
                .append(Component.text(" • Requested by ", NamedTextColor.GRAY)).append(value(entry.requester()));
    }

    private static String time(long position, long length) {
        return Durations.format(position) + " / " + Durations.format(length);
    }

    /** 20 bars, played part in the accent colour. */
    private static Component progressBar(long position, long length) {
        int filled = length <= 0 ? 0 : (int) Math.clamp(position * 20 / length, 0, 20);
        return Component.text("▍".repeat(filled), CUSTOM)
                .append(Component.text("▍".repeat(20 - filled), NamedTextColor.DARK_GRAY))
                .decoration(TextDecoration.ITALIC, false);
    }

    // ---------------------------------------------------------------
    // Admin
    // ---------------------------------------------------------------

    public static final Component RELOADED = info("Config reloaded. (Changes to the youtube section need a restart.)");
    public static final Component VOICECHAT_ALREADY_REGISTERED = error("Already connected to Simple Voice Chat.");
    public static final Component VOICECHAT_REGISTER_ATTEMPTED = info("Tried to connect to Simple Voice Chat again.");
    public static final Component VOICECHAT_SERVICE_MISSING = error("Simple Voice Chat's service isn't available. Is it installed?");

    // ---------------------------------------------------------------
    // Chat prompt
    // ---------------------------------------------------------------

    public static final Component LINK_PROMPT = PREFIX.append(white("Paste a "))
            .append(Component.text("Spotify", SPOTIFY)).append(white(", YouTube or SoundCloud link (or type a song name) in chat. Type "))
            .append(value("cancel")).append(white(" to stop."));
    public static final Component PROMPT_CANCELLED = info("Cancelled.");

    // ---------------------------------------------------------------
    // Menus
    // ---------------------------------------------------------------

    public static final Component MAIN_TITLE = Component.text("Music", CUSTOM);
    public static final Component SEARCH_TITLE = Component.text("Search results", CUSTOM);
    public static final Component ANVIL_SEARCH_TITLE = Component.text("Song name", CUSTOM);
    public static final Component ANVIL_SPOTIFY_TITLE = Component.text("Search Spotify", SPOTIFY);

    // Text input dialogs
    public static final Component TEXT_INPUT_CONFIRM = Component.text("Confirm", NamedTextColor.GREEN);
    public static final Component TEXT_INPUT_CANCEL = Component.text("Cancel", NamedTextColor.RED);

    public static Component queueTitle(int page, int pages) {
        return Component.text("Queue" + (pages > 1 ? " (" + (page + 1) + "/" + pages + ")" : ""), CUSTOM);
    }

    private static Component item(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static Component name(String text) {
        return item(text, CUSTOM).decorate(TextDecoration.BOLD);
    }

    private static Component lore(String text) {
        return item(text, NamedTextColor.GRAY);
    }

    private static Component loreValue(String label, Object value) {
        return lore(label + ": ").append(item(String.valueOf(value), NamedTextColor.WHITE));
    }

    private static Component hint(String click, String action) {
        return item(click + ": ", NamedTextColor.YELLOW).append(item(action, NamedTextColor.WHITE));
    }

    public static final Component BLANK = Component.empty();
    public static final Component FILLER_NAME = Component.text(" ");

    // Now playing
    public static Component nowPlayingName(QueueEntry entry) {
        return entry == null ? name("Nothing playing") : item(entry.title(), entry.isSpotify() ? SPOTIFY : CUSTOM).decorate(TextDecoration.BOLD);
    }

    public static List<Component> nowPlayingLore(QueueEntry entry, long position, boolean paused, int queued, boolean inGroup) {
        List<Component> lore = new ArrayList<>();
        if (!inGroup) {
            lore.add(item("Join a voice chat group to play music.", NamedTextColor.RED));
            return lore;
        }
        if (entry == null) {
            lore.add(lore("Search for a song or paste a link below."));
            return lore;
        }
        lore.add(loreValue("Artist", entry.author()));
        lore.add(loreValue("From", entry.sourceName()));
        lore.add(loreValue("Requested by", entry.requester()));
        lore.add(BLANK);
        lore.add(progressBar(position, entry.length()).append(item(" " + time(position, entry.length()), NamedTextColor.GRAY)));
        if (paused) lore.add(item("Paused", NamedTextColor.YELLOW));
        lore.add(BLANK);
        lore.add(loreValue("Songs queued", queued));
        return lore;
    }

    // Controls
    public static Component pauseName(boolean paused) {
        return name(paused ? "Resume" : "Pause");
    }

    public static List<Component> pauseLore(boolean paused) {
        return List.of(hint("Click", paused ? "resume the music" : "pause the music"));
    }

    public static final Component SKIP_NAME = name("Skip");

    public static List<Component> skipLore(QueueEntry upNext) {
        return List.of(
                upNext == null ? lore("Nothing queued after this song.") : loreValue("Up next", upNext.title()),
                BLANK,
                hint("Click", "skip this song")
        );
    }

    public static final Component STOP_NAME = name("Stop");
    public static final List<Component> STOP_LORE = List.of(lore("Stops the music and clears the queue."), BLANK, hint("Click", "stop"));

    public static Component loopName(LoopMode mode) {
        return name("Loop: " + mode.displayName());
    }

    public static List<Component> loopLore(LoopMode current) {
        List<Component> lore = new ArrayList<>();
        for (LoopMode mode : LoopMode.values()) {
            lore.add(mode == current
                    ? item("» " + mode.displayName(), CUSTOM)
                    : item("  " + mode.displayName(), NamedTextColor.GRAY));
        }
        lore.add(BLANK);
        lore.add(hint("Click", "change"));
        return lore;
    }

    public static final Component SHUFFLE_NAME = name("Shuffle");
    public static final List<Component> SHUFFLE_LORE = List.of(lore("Shuffles the queued songs."), BLANK, hint("Click", "shuffle"));

    public static final Component CLEAR_NAME = name("Clear queue");

    public static List<Component> clearLore(int queued) {
        return List.of(loreValue("Songs queued", queued), BLANK, hint("Click", "remove every queued song"));
    }

    public static Component volumeName(int volume) {
        return name("Volume: " + volume + "%");
    }

    public static final List<Component> VOLUME_LORE = List.of(
            hint("Left-click", "+10%"), hint("Right-click", "-10%"), hint("Shift-click", "±1%"));

    public static Component bassBoostName(int percent) {
        return name("Bass boost: " + percent + "%");
    }

    public static final List<Component> BASS_BOOST_LORE = List.of(hint("Left-click", "+25%"), hint("Right-click", "-25%"));

    public static final Component SEEK_NAME = name("Seek");

    public static List<Component> seekLore(QueueEntry entry, long position) {
        return List.of(
                entry == null ? lore("Nothing playing.") : loreValue("Position", time(position, entry.length())),
                BLANK,
                hint("Left-click", "forward 10s"), hint("Right-click", "back 10s"), hint("Shift-click", "±30s"));
    }

    public static Component searchSourceName(String source) {
        return name("Search " + source);
    }

    public static List<Component> searchSourceLore(String source) {
        return List.of(lore("Find songs on " + source + "."), BLANK, hint("Click", "type a song name"));
    }

    public static final Component SEARCH_SPOTIFY_NAME = item("Search Spotify", SPOTIFY).decorate(TextDecoration.BOLD);

    public static List<Component> searchSpotifyLore(boolean available) {
        return available
                ? List.of(lore("Find songs on Spotify."), BLANK, hint("Click", "type a song name"))
                : List.of(item("Needs Spotify API keys in config.yml.", NamedTextColor.RED),
                        lore("Spotify links still work without them."));
    }

    public static final Component LINK_NAME = name("Play a link");
    public static final List<Component> LINK_LORE = List.of(
            lore("Spotify songs, albums, playlists and artists,"),
            lore("YouTube, SoundCloud and more."),
            BLANK,
            hint("Click", "paste it in chat"),
            lore("Or use /music play <link>"));

    public static final Component QUEUE_NAME = name("Queue");

    public static List<Component> queueLore(List<QueueEntry> queue) {
        List<Component> lore = new ArrayList<>();
        lore.add(loreValue("Songs queued", queue.size()));
        for (int i = 0; i < Math.min(5, queue.size()); i++) {
            lore.add(item((i + 1) + ". " + queue.get(i).title(), NamedTextColor.WHITE));
        }
        if (queue.size() > 5) lore.add(lore("...and " + (queue.size() - 5) + " more"));
        lore.add(BLANK);
        lore.add(hint("Click", "open the queue"));
        return lore;
    }

    public static final Component CLOSE_NAME = item("Close", NamedTextColor.RED).decorate(TextDecoration.BOLD);
    public static final Component BACK_NAME = name("Back");
    public static final Component PREVIOUS_PAGE_NAME = name("Previous page");
    public static final Component NEXT_PAGE_NAME = name("Next page");

    // Queue menu
    public static Component queueEntryName(int position, QueueEntry entry) {
        return item("#" + position + " ", NamedTextColor.GRAY)
                .append(item(entry.title(), entry.isSpotify() ? SPOTIFY : CUSTOM));
    }

    public static List<Component> queueEntryLore(QueueEntry entry, boolean canSave) {
        List<Component> lore = new ArrayList<>(List.of(
                loreValue("Artist", entry.author()),
                loreValue("Length", Durations.format(entry.length())),
                loreValue("From", entry.sourceName()),
                loreValue("Requested by", entry.requester()),
                BLANK,
                hint("Left-click", "play next"),
                hint("Shift-click", "skip to this song"),
                hint("Right-click", "remove")));
        if (canSave) lore.add(hint("Q", "save to a playlist"));
        return lore;
    }

    // Search menu
    public static Component resultName(SearchResult result) {
        return item(result.title(), result.isSpotify() ? SPOTIFY : CUSTOM);
    }

    public static List<Component> resultLore(SearchResult result, boolean canSave) {
        List<Component> lore = new ArrayList<>();
        lore.add(loreValue("Artist", result.author()));
        if (result.album() != null) lore.add(loreValue("Album", result.album()));
        lore.add(loreValue("Length", Durations.format(result.length())));
        lore.add(BLANK);
        lore.add(hint("Left-click", "add to the queue"));
        lore.add(hint("Shift-click", "play next"));
        if (canSave) lore.add(hint("Right-click", "save to a playlist"));
        return lore;
    }

    public static Component searchInfoName(String query) {
        return name("Results for \"" + query + "\"");
    }

    public static List<Component> searchInfoLore(String provider, int count) {
        return List.of(loreValue("Searched", provider), loreValue("Results", count));
    }

    public static Component switchProviderName(String provider) {
        return provider.equals("Spotify")
                ? item("Search Spotify instead", SPOTIFY).decorate(TextDecoration.BOLD)
                : name("Search " + provider + " instead");
    }

    public static final List<Component> SWITCH_PROVIDER_LORE = List.of(hint("Click", "search the same name there"));

    // ---------------------------------------------------------------
    // Playlists - chat
    // ---------------------------------------------------------------

    private static Component playlistName(Playlist playlist) {
        return value(playlist.name());
    }

    private static Component savedSong(SavedSong song) {
        return Component.text(song.title(), song.isSpotify() ? SPOTIFY : CUSTOM)
                .append(white(" by ")).append(value(song.author()));
    }

    public static final Component PLAYLIST_GONE = error("That playlist was deleted.");
    public static final Component PLAYLIST_NOT_YOURS = error("You can only edit your own playlists.");
    public static final Component PLAYLIST_BAD_NAME = error("Playlist names can be 1-24 letters, numbers, _ or -.");
    public static final Component PLAYLIST_NOTHING_TO_ADD = error("There's nothing that can be saved there.");
    public static final Component PLAYLIST_EMPTY = error("That playlist has no songs yet.");
    public static final Component NOT_IN_PLAYLIST = error("That song isn't in the playlist any more.");
    public static final Component NO_EDITABLE_PLAYLISTS = error("You don't have any playlists you can add songs to.");
    public static final Component PLAYLIST_USAGE = usage("/music playlist <list|create|delete|rename|add|remove|clear|play|shuffle|view> ...");

    public static Component playlistNotFound(String name) {
        return error("There's no playlist called " + name + ".");
    }

    public static Component playlistNameTaken(String name) {
        return error("There's already a playlist called " + name + ".");
    }

    public static Component playlistLimit(int max) {
        return error("You already have " + max + " playlists, the most you can have.");
    }

    public static Component playlistFull(Playlist playlist, int max) {
        return error(playlist.name() + " is full (" + max + " songs).");
    }

    public static Component playlistTrimmed(int skipped, int max) {
        return error(skipped + " songs weren't saved because playlists are limited to " + max + " songs.");
    }

    public static Component playlistCreated(Playlist playlist) {
        return PREFIX.append(white("Created the playlist ")).append(playlistName(playlist)).append(white("."));
    }

    public static Component playlistRenamed(String oldName, String newName) {
        return PREFIX.append(white("Renamed ")).append(value(oldName)).append(white(" to ")).append(value(newName)).append(white("."));
    }

    public static Component playlistDeleted(String name) {
        return PREFIX.append(white("Deleted the playlist ")).append(value(name)).append(white("."));
    }

    public static Component playlistSongAdded(SavedSong song, Playlist playlist) {
        return PREFIX.append(white("Saved ")).append(savedSong(song)).append(white(" to ")).append(playlistName(playlist)).append(white("."));
    }

    public static Component playlistSongsAdded(int count, Playlist playlist) {
        return PREFIX.append(white("Saved ")).append(value(count)).append(white(" songs to ")).append(playlistName(playlist)).append(white("."));
    }

    public static Component playlistSongRemoved(SavedSong song, Playlist playlist) {
        return PREFIX.append(white("Removed ")).append(savedSong(song)).append(white(" from ")).append(playlistName(playlist)).append(white("."));
    }

    public static Component playlistCleared(Playlist playlist) {
        return PREFIX.append(white("Removed every song from ")).append(playlistName(playlist)).append(white("."));
    }

    public static Component addSongPrompt(Playlist playlist) {
        return PREFIX.append(white("Type a song name or paste a link (Spotify albums/playlists add every song) to save it to "))
                .append(playlistName(playlist)).append(white(". Type ")).append(value("cancel")).append(white(" to stop."));
    }

    /** /music playlist list */
    public static Component playlistList(List<Playlist> playlists) {
        if (playlists.isEmpty()) return info("There are no playlists yet.");
        TextComponent.Builder builder = Component.text().append(PREFIX).append(white("Playlists:"));
        for (Playlist playlist : playlists) {
            builder.append(Component.newline())
                    .append(Component.text(" " + playlist.name(), CUSTOM)
                            .clickEvent(ClickEvent.runCommand("/music playlist view " + playlist.name()))
                            .hoverEvent(HoverEvent.showText(Component.text("Click to open", NamedTextColor.GRAY))))
                    .append(Component.text(" - " + playlist.size() + " songs, by " + playlist.ownerName(), NamedTextColor.GRAY));
        }
        return builder.build();
    }

    // ---------------------------------------------------------------
    // Playlists - menus
    // ---------------------------------------------------------------

    public static final Component PLAYLISTS_TITLE = Component.text("Playlists", CUSTOM);
    public static final Component PICKER_TITLE = Component.text("Save to playlist", CUSTOM);
    public static final Component CONFIRM_DELETE_TITLE = Component.text("Delete playlist?", NamedTextColor.RED);
    public static final Component ANVIL_PLAYLIST_NAME = Component.text("Playlist name", CUSTOM);
    public static final Component ANVIL_RENAME_TITLE = Component.text("New name", CUSTOM);

    public static Component playlistTitle(Playlist playlist) {
        return Component.text("Playlist: " + playlist.name(), CUSTOM);
    }

    public static final Component PLAYLISTS_BUTTON_NAME = name("Playlists");

    public static List<Component> playlistsButtonLore(int count) {
        return List.of(loreValue("Playlists", count), BLANK, hint("Click", "browse playlists"));
    }

    public static final Component SAVE_CURRENT_NAME = name("Save current song");

    public static List<Component> saveCurrentLore(QueueEntry current) {
        return current == null
                ? List.of(lore("Nothing is playing."))
                : List.of(loreValue("Song", current.title()), BLANK, hint("Click", "save it to a playlist"));
    }

    public static Component playlistItemName(Playlist playlist) {
        return name(playlist.name());
    }

    public static List<Component> playlistItemLore(Playlist playlist) {
        return List.of(
                loreValue("By", playlist.ownerName()),
                loreValue("Songs", playlist.size()),
                loreValue("Length", Durations.format(playlist.totalLength())),
                BLANK,
                hint("Left-click", "play"),
                hint("Shift-click", "shuffle play"),
                hint("Right-click", "open"));
    }

    public static Component playlistsInfoName(int count) {
        return name(count + (count == 1 ? " playlist" : " playlists"));
    }

    public static List<Component> playlistsInfoLore(int page, int pages) {
        return List.of(loreValue("Page", (page + 1) + "/" + pages));
    }

    public static final Component CREATE_PLAYLIST_NAME = item("Create playlist", NamedTextColor.GREEN).decorate(TextDecoration.BOLD);
    public static final List<Component> CREATE_PLAYLIST_LORE = List.of(hint("Click", "type a name"));
    public static final List<Component> CREATE_AND_ADD_LORE = List.of(lore("Makes a new playlist and saves"), lore("the song to it."), BLANK, hint("Click", "type a name"));

    public static Component savedSongName(int position, SavedSong song) {
        return item("#" + position + " ", NamedTextColor.GRAY).append(item(song.title(), song.isSpotify() ? SPOTIFY : CUSTOM));
    }

    public static List<Component> savedSongLore(SavedSong song, boolean editable) {
        List<Component> lore = new ArrayList<>(List.of(
                loreValue("Artist", song.author()),
                loreValue("Length", Durations.format(song.length())),
                loreValue("From", song.sourceName()),
                BLANK,
                hint("Left-click", "add to the queue"),
                hint("Shift-click", "play next")));
        if (editable) lore.add(hint("Right-click", "remove from playlist"));
        return lore;
    }

    public static List<Component> playlistInfoLore(Playlist playlist, int page, int pages) {
        return List.of(
                loreValue("By", playlist.ownerName()),
                loreValue("Songs", playlist.size()),
                loreValue("Length", Durations.format(playlist.totalLength())),
                loreValue("Page", (page + 1) + "/" + pages));
    }

    public static final Component PLAY_ALL_NAME = name("Play all");
    public static final List<Component> PLAY_ALL_LORE = List.of(hint("Click", "queue every song"));
    public static final Component SHUFFLE_PLAY_NAME = name("Shuffle play");
    public static final List<Component> SHUFFLE_PLAY_LORE = List.of(hint("Click", "queue every song, shuffled"));
    public static final Component ADD_SONG_NAME = item("Add songs", NamedTextColor.GREEN).decorate(TextDecoration.BOLD);
    public static final List<Component> ADD_SONG_LORE = List.of(
            hint("Left-click", "add the song playing now"),
            hint("Right-click", "type a song or paste a link"),
            lore("Spotify albums/playlists add every song."));
    public static final Component RENAME_NAME = name("Rename");
    public static final List<Component> RENAME_LORE = List.of(hint("Click", "type a new name"));
    public static final Component DELETE_NAME = item("Delete playlist", NamedTextColor.RED).decorate(TextDecoration.BOLD);
    public static final List<Component> DELETE_LORE = List.of(hint("Click", "delete (asks first)"));

    public static List<Component> pickerItemLore(Playlist playlist) {
        return List.of(loreValue("Songs", playlist.size()), loreValue("By", playlist.ownerName()), BLANK, hint("Click", "save here"));
    }

    public static Component pickerInfoName(List<SavedSong> songs) {
        return songs.size() == 1 ? name(songs.getFirst().title()) : name(songs.size() + " songs");
    }

    public static final List<Component> PICKER_INFO_LORE = List.of(lore("Pick a playlist to save this to."));

    public static final Component CANCEL_NAME = item("Cancel", NamedTextColor.RED).decorate(TextDecoration.BOLD);
    public static final List<Component> CANCEL_DELETE_LORE = List.of(lore("Keep the playlist."));
    public static final Component CONFIRM_NAME = item("Delete", NamedTextColor.GREEN).decorate(TextDecoration.BOLD);

    // ---------------------------------------------------------------
    // Voice chat groups / events - chat
    // ---------------------------------------------------------------

    public static final Component GROUP_CREATE_DENIED = error("You don't have permission to create voice chat groups. "
            + "Join an existing group or an event (/music event) instead.");
    public static final Component GROUP_MUTED_ACTION_BAR = Component.text("You can't talk in voice chat groups", NamedTextColor.RED);
    public static final Component EVENT_MUTED_ACTION_BAR = Component.text("Only the event host can talk here - enjoy the music!", NamedTextColor.RED);
    public static final Component EVENT_HOST_ONLY = error("Only the event host can do that here.");
    public static final Component EVENT_BAD_NAME = error("Event names can be 1-24 letters, numbers, _ or -.");
    public static final Component EVENT_GONE = error("That event has ended.");
    public static final Component NOT_IN_EVENT = error("You aren't in an event.");
    public static final Component NOT_IN_EVENT_NAME_IT = error("You aren't in an event - add the event's name.");
    public static final Component EVENT_USAGE = usage("/music event [list|join <event>|leave|create <name> [password]|end [event]|host <player> [event]|unhost <player> [event]|playlist <event> <playlist|none> [shuffle]]");

    public static Component eventNotFound(String name) {
        return error("There's no event called " + name + ".");
    }

    public static Component eventNameTaken(String name) {
        return error("There's already an event called " + name + ".");
    }

    public static Component playerNotFound(String name) {
        return error("Couldn't find a player called " + name + ".");
    }

    public static Component eventCreated(VoiceEvent event) {
        return PREFIX.append(white("Started the event ")).append(value(event.name()))
                .append(white(event.hasPassword() ? " (with a password)" : ""))
                .append(white(". You're the host: only hosts can talk and control the music. Add co-hosts with "))
                .append(value("/music event host <player>")).append(white("."));
    }

    /** Sent to everyone who can join events. */
    public static Component eventAnnouncement(VoiceEvent event, String host) {
        return PREFIX.append(value(host)).append(white(" started the event ")).append(value(event.name()))
                .append(white("! "))
                .append(Component.text("[Click to join]", NamedTextColor.GREEN, TextDecoration.BOLD)
                        .clickEvent(ClickEvent.runCommand("/music event join " + event.name()))
                        .hoverEvent(HoverEvent.showText(Component.text("Join " + event.name(), NamedTextColor.GRAY))));
    }

    public static Component eventJoined(VoiceEvent event, boolean host) {
        return PREFIX.append(white("You joined ")).append(value(event.name()))
                .append(white(host ? ". You're a host: you can talk and control the music."
                        : ". Only the host can talk here. Leave with /music event leave."));
    }

    public static Component eventLeft(VoiceEvent event) {
        return PREFIX.append(white("You left ")).append(value(event.name())).append(white("."));
    }

    public static Component eventEnded(VoiceEvent event, String by) {
        return PREFIX.append(value(by)).append(white(" ended the event ")).append(value(event.name())).append(white(". Thanks for coming!"));
    }

    public static Component eventEndedSelf(VoiceEvent event) {
        return PREFIX.append(white("Ended the event ")).append(value(event.name())).append(white("."));
    }

    public static Component hostAdded(String name, VoiceEvent event) {
        return PREFIX.append(value(name)).append(white(" is now a host of ")).append(value(event.name())).append(white("."));
    }

    public static Component hostRemoved(String name, VoiceEvent event) {
        return PREFIX.append(value(name)).append(white(" is no longer a host of ")).append(value(event.name())).append(white("."));
    }

    public static Component alreadyHost(String name) {
        return error(name + " is already a host.");
    }

    public static Component notHost(String name) {
        return error(name + " isn't a host.");
    }

    public static Component youAreHost(VoiceEvent event) {
        return PREFIX.append(white("You're now a host of ")).append(value(event.name()))
                .append(white(": you can talk and control the music there."));
    }

    public static Component youAreNoLongerHost(VoiceEvent event) {
        return PREFIX.append(white("You're no longer a host of ")).append(value(event.name())).append(white("."));
    }

    /** /music event list */
    public static Component eventList(List<VoiceEvent> events) {
        if (events.isEmpty()) return info("There are no events right now.");
        TextComponent.Builder builder = Component.text().append(PREFIX).append(white("Events:"));
        for (VoiceEvent event : events) {
            builder.append(Component.newline())
                    .append(Component.text(" " + event.name(), CUSTOM)
                            .clickEvent(ClickEvent.runCommand("/music event join " + event.name()))
                            .hoverEvent(HoverEvent.showText(Component.text("Click to join", NamedTextColor.GRAY))))
                    .append(Component.text(" - hosted by " + event.createdBy() + (event.hasPassword() ? " (password)" : ""), NamedTextColor.GRAY));
        }
        return builder.build();
    }

    // ---------------------------------------------------------------
    // Events - menus
    // ---------------------------------------------------------------

    public static final Component EVENTS_TITLE = Component.text("Events", CUSTOM);
    public static final Component ANVIL_EVENT_NAME = Component.text("Event name", CUSTOM);
    public static final Component EVENTS_BUTTON_NAME = name("Events");

    public static List<Component> eventsButtonLore(int count) {
        return List.of(loreValue("Running", count), lore("Discos and shows: listen to the"), lore("music and the host."),
                BLANK, hint("Click", "see events"));
    }

    public static Component eventItemName(VoiceEvent event) {
        return name(event.name());
    }

    public static List<Component> eventItemLore(VoiceEvent event, String hosts, int members, boolean here, boolean manager,
                                                boolean canSetPlaylist) {
        List<Component> lore = new ArrayList<>(List.of(
                loreValue("Hosts", hosts),
                loreValue("Listening", members)));
        if (event.playlistName() != null) {
            lore.add(loreValue("Looping", event.playlistName() + (event.shuffle() ? " (shuffled)" : "")));
        }
        if (event.hasPassword()) lore.add(lore("Has a password (joining here skips it)."));
        lore.add(BLANK);
        lore.add(here ? item("You're here", NamedTextColor.GREEN) : lore("Only the hosts can talk."));
        lore.add(hint("Click", here ? "leave" : "join"));
        if (canSetPlaylist) lore.add(hint("Shift-left-click", "choose a looping playlist"));
        if (manager) lore.add(hint("Shift-right-click", "end the event"));
        return lore;
    }

    public static Component eventPlaylistSet(VoiceEvent event, Playlist playlist, boolean shuffle) {
        return PREFIX.append(value(event.name())).append(white(" now loops the playlist ")).append(value(playlist.name()))
                .append(white((shuffle ? " (shuffled)" : "") + ". It plays while anyone is there, pauses when it's empty and "
                        + "keeps going after restarts."));
    }

    public static Component eventPlaylistCleared(VoiceEvent event) {
        return PREFIX.append(value(event.name())).append(white(" no longer loops a playlist."));
    }

    public static Component eventAutoplayStarted(VoiceEvent event, Playlist playlist) {
        return PREFIX.append(white("Welcome to ")).append(value(event.name())).append(white("! Playing "))
                .append(value(playlist.name())).append(white(" on loop."));
    }

    public static Component eventPlaylistTitle(VoiceEvent event) {
        return Component.text("Loop playlist: " + event.name(), CUSTOM);
    }

    public static List<Component> eventPlaylistChoiceLore(Playlist playlist, boolean selected, boolean shuffle) {
        List<Component> lore = new ArrayList<>(List.of(
                loreValue("Songs", playlist.size()),
                loreValue("Length", Durations.format(playlist.totalLength())),
                BLANK));
        if (selected) lore.add(item("Looping now" + (shuffle ? " (shuffled)" : ""), NamedTextColor.GREEN));
        lore.add(hint("Left-click", "loop in order"));
        lore.add(hint("Right-click", "loop shuffled"));
        return lore;
    }

    public static final Component EVENT_NO_PLAYLIST_NAME = item("No playlist", NamedTextColor.RED).decorate(TextDecoration.BOLD);
    public static final List<Component> EVENT_NO_PLAYLIST_LORE = List.of(lore("Stop looping a playlist; the host"), lore("plays music by hand."),
            BLANK, hint("Click", "stop looping"));

    public static Component eventsInfoName(int count) {
        return name(count + (count == 1 ? " event" : " events"));
    }

    public static final List<Component> EVENTS_INFO_LORE = List.of(lore("Join an event to hear its music"), lore("and host. You can't talk in events."));
    public static final Component CREATE_EVENT_NAME = item("Start event", NamedTextColor.GREEN).decorate(TextDecoration.BOLD);
    public static final List<Component> CREATE_EVENT_LORE = List.of(lore("Makes a voice chat group where"), lore("only you (the host) can talk."),
            lore("For a password: /music event create"), lore("<name> <password>"), BLANK, hint("Click", "type a name"));

    public static List<Component> confirmDeleteLore(Playlist playlist) {
        return List.of(item("Deletes " + playlist.name() + " and its " + playlist.size() + " songs.", NamedTextColor.RED),
                item("This can't be undone.", NamedTextColor.RED));
    }
}
