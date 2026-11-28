package me.sbpro.cybervoicechatmusic.menu;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import de.maxhenkel.voicechat.api.Group;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.Permissions;
import me.sbpro.cybervoicechatmusic.playlist.SavedSong;
import me.sbpro.cybervoicechatmusic.audio.GroupPlayer;
import me.sbpro.cybervoicechatmusic.audio.GroupSettings;
import me.sbpro.cybervoicechatmusic.audio.QueueEntry;
import me.sbpro.cybervoicechatmusic.music.MusicController;
import me.sbpro.cybervoicechatmusic.music.MusicController.SearchProvider;
import me.sbpro.cybervoicechatmusic.util.AnvilInput;

/**
 * 45-slot /music menu.
 * Row 1: now playing (4). Row 2: pause, skip, stop, loop, shuffle, clear. Row 3: volume, bass boost, seek.
 * Row 4: search source, search Spotify, play a link, queue. Row 5: playlists, close, save current song.
 */
public class MainMenu extends MusicMenu {

    private static final int NOW_PLAYING = 4;
    private static final int PAUSE = 10, SKIP = 11, STOP = 12, LOOP = 14, SHUFFLE = 15, CLEAR = 16;
    private static final int VOLUME = 20, BASS_BOOST = 22, SEEK = 24;
    private static final int SEARCH_SOURCE = 28, SEARCH_SPOTIFY = 30, LINK = 32, QUEUE = 34;
    private static final int EVENTS = 36, PLAYLISTS = 38, CLOSE = 40, SAVE_CURRENT = 42;

    public MainMenu(CyberVoiceChatMusic plugin) {
        super(plugin, 45, Messages.MAIN_TITLE);
    }

    @Override
    public boolean liveRefresh() {
        return true;
    }

    @Override
    public void render(Player viewer) {
        MusicController controller = plugin.controller();
        Group group = controller.group(viewer);
        GroupPlayer music = group == null ? null : plugin.musicManager().find(group.getId());
        GroupSettings settings = group == null ? new GroupSettings() : plugin.musicManager().settings(group.getId());
        QueueEntry current = music == null ? null : music.current();
        List<QueueEntry> queue = music == null ? List.of() : music.queue();
        long position = music == null ? 0 : music.position();
        boolean paused = music != null && music.isPaused();

        fill();
        inventory.setItem(NOW_PLAYING, item(disc(current), Messages.nowPlayingName(current),
                Messages.nowPlayingLore(current, position, paused, queue.size(), group != null)));

        inventory.setItem(PAUSE, item(paused ? Material.LIME_DYE : Material.YELLOW_DYE, Messages.pauseName(paused), Messages.pauseLore(paused)));
        inventory.setItem(SKIP, item(Material.SPECTRAL_ARROW, Messages.SKIP_NAME, Messages.skipLore(queue.isEmpty() ? null : queue.getFirst())));
        inventory.setItem(STOP, item(Material.RED_DYE, Messages.STOP_NAME, Messages.STOP_LORE));
        inventory.setItem(LOOP, item(Material.REPEATER, Messages.loopName(settings.loop), Messages.loopLore(settings.loop)));
        inventory.setItem(SHUFFLE, item(Material.HOPPER, Messages.SHUFFLE_NAME, Messages.SHUFFLE_LORE));
        inventory.setItem(CLEAR, item(Material.CAULDRON, Messages.CLEAR_NAME, Messages.clearLore(queue.size())));

        inventory.setItem(VOLUME, item(Material.NOTE_BLOCK, Messages.volumeName(settings.volume), Messages.VOLUME_LORE));
        inventory.setItem(BASS_BOOST, item(Material.SCULK_SENSOR, Messages.bassBoostName(settings.bassBoost), Messages.BASS_BOOST_LORE));
        inventory.setItem(SEEK, item(Material.CLOCK, Messages.SEEK_NAME, Messages.seekLore(current, position)));

        String source = controller.providerName(SearchProvider.SOURCE);
        inventory.setItem(SEARCH_SOURCE, item(Material.SPYGLASS, Messages.searchSourceName(source), Messages.searchSourceLore(source)));
        inventory.setItem(SEARCH_SPOTIFY, item(Material.EMERALD, Messages.SEARCH_SPOTIFY_NAME,
                Messages.searchSpotifyLore(plugin.spotify().canSearch())));
        inventory.setItem(LINK, item(Material.NAME_TAG, Messages.LINK_NAME, Messages.LINK_LORE));
        inventory.setItem(QUEUE, item(Material.BOOK, Messages.QUEUE_NAME, Messages.queueLore(queue)));

        if (plugin.eventService().canJoin(viewer)) {
            inventory.setItem(EVENTS, item(Material.BELL, Messages.EVENTS_BUTTON_NAME, Messages.eventsButtonLore(plugin.events().all().size())));
        }
        if (plugin.playlistService().canView(viewer)) {
            inventory.setItem(PLAYLISTS, item(Material.CHISELED_BOOKSHELF, Messages.PLAYLISTS_BUTTON_NAME,
                    Messages.playlistsButtonLore(plugin.playlists().all().size())));
        }
        inventory.setItem(CLOSE, item(Material.BARRIER, Messages.CLOSE_NAME, List.of()));
        if (plugin.playlistService().canCreate(viewer) || !plugin.playlistService().editable(viewer).isEmpty()) {
            inventory.setItem(SAVE_CURRENT, item(Material.WRITABLE_BOOK, Messages.SAVE_CURRENT_NAME, Messages.saveCurrentLore(current)));
        }
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        MusicController controller = plugin.controller();
        boolean shift = click.isShiftClick();
        boolean right = click.isRightClick();

        switch (slot) {
            case PAUSE -> controller.togglePause(player);
            case SKIP -> controller.skip(player);
            case STOP -> controller.stop(player);
            case LOOP -> controller.cycleLoop(player);
            case SHUFFLE -> controller.shuffle(player);
            case CLEAR -> controller.clear(player);
            case VOLUME -> controller.changeVolume(player, (shift ? 1 : 10) * (right ? -1 : 1));
            case BASS_BOOST -> controller.changeBassBoost(player, right ? -25 : 25);
            case SEEK -> controller.seekBy(player, (shift ? 30_000L : 10_000L) * (right ? -1 : 1));
            case SEARCH_SOURCE -> askSearch(player, SearchProvider.SOURCE);
            case SEARCH_SPOTIFY -> {
                if (!plugin.spotify().canSearch()) {
                    player.playSound(Messages.SOUND_DENY);
                    player.sendMessage(Messages.SPOTIFY_SEARCH_NEEDS_KEYS);
                    return;
                }
                askSearch(player, SearchProvider.SPOTIFY);
            }
            case LINK -> {
                player.closeInventory();
                plugin.menuListener().promptLink(player);
            }
            case QUEUE -> later(() -> QueueMenu.show(plugin, player, 0));
            case EVENTS -> {
                if (!plugin.eventService().canJoin(player)) return;
                later(() -> new EventsMenu(plugin).open(player));
            }
            case PLAYLISTS -> {
                if (!plugin.controller().check(player, Permissions.PLAYLIST)) return;
                later(() -> new PlaylistsMenu(plugin, 0).open(player));
            }
            case SAVE_CURRENT -> {
                QueueEntry current = plugin.playlistService().currentSong(player);
                if (current == null) return;
                later(() -> PlaylistPickerMenu.show(plugin, player, List.of(SavedSong.of(current)),
                        () -> new MainMenu(plugin).open(player)));
            }
            case CLOSE -> player.closeInventory();
            default -> {
                return;
            }
        }
        player.playSound(Messages.SOUND_CLICK);
        // Actions finish this tick; redraw so the change shows straight away
        if (player.getOpenInventory().getTopInventory().getHolder(false) == this) {
            render(player);
        }
    }

    private void askSearch(Player player, SearchProvider provider) {
        later(() -> AnvilInput.open(plugin, player,
                provider == SearchProvider.SPOTIFY ? Messages.ANVIL_SPOTIFY_TITLE : Messages.ANVIL_SEARCH_TITLE,
                Material.PAPER, "",
                text -> plugin.controller().search(player, text, provider),
                () -> new MainMenu(plugin).open(player)));
    }
}
