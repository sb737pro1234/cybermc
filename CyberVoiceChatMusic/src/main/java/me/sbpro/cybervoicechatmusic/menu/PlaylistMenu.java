package me.sbpro.cybervoicechatmusic.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.playlist.Playlist;
import me.sbpro.cybervoicechatmusic.playlist.PlaylistService;
import me.sbpro.cybervoicechatmusic.playlist.SavedSong;
import me.sbpro.cybervoicechatmusic.util.AnvilInput;

/**
 * 54-slot view of one playlist: 45 songs per page. Bottom row: back, play all, shuffle, pages, info and
 * (for editors) add song, rename, delete.
 */
public class PlaylistMenu extends MusicMenu {

    private static final int PAGE_SIZE = 45;
    private static final int BACK = 45, PLAY = 46, SHUFFLE = 47, PREVIOUS = 48, INFO = 49, NEXT = 50,
            ADD = 51, RENAME = 52, DELETE = 53;

    private final Playlist playlist;
    private int page;
    private int pages = 1;
    private final Map<Integer, SavedSong> shown = new HashMap<>();

    public PlaylistMenu(CyberVoiceChatMusic plugin, Playlist playlist, int page) {
        super(plugin, 54, Messages.playlistTitle(playlist));
        this.playlist = playlist;
        this.page = page;
    }

    @Override
    public void render(Player viewer) {
        boolean editable = plugin.playlistService().canEdit(viewer, playlist);
        List<SavedSong> songs = playlist.songs();
        pages = Math.max(1, (songs.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.clamp(page, 0, pages - 1);

        inventory.clear();
        shown.clear();
        for (int i = 0; i < PAGE_SIZE; i++) {
            int index = page * PAGE_SIZE + i;
            if (index >= songs.size()) break;
            SavedSong song = songs.get(index);
            shown.put(i, song);
            inventory.setItem(i, item(disc(song.sourceName()), Messages.savedSongName(index + 1, song),
                    Messages.savedSongLore(song, editable)));
        }

        for (int slot = PAGE_SIZE; slot < 54; slot++) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, Messages.FILLER_NAME, List.of()));
        }
        inventory.setItem(BACK, item(Material.ARROW, Messages.BACK_NAME, List.of()));
        inventory.setItem(PLAY, item(Material.JUKEBOX, Messages.PLAY_ALL_NAME, Messages.PLAY_ALL_LORE));
        inventory.setItem(SHUFFLE, item(Material.HOPPER, Messages.SHUFFLE_PLAY_NAME, Messages.SHUFFLE_PLAY_LORE));
        if (page > 0) inventory.setItem(PREVIOUS, item(Material.PAPER, Messages.PREVIOUS_PAGE_NAME, List.of()));
        if (page < pages - 1) inventory.setItem(NEXT, item(Material.PAPER, Messages.NEXT_PAGE_NAME, List.of()));
        inventory.setItem(INFO, item(Material.BOOK, Messages.playlistItemName(playlist), Messages.playlistInfoLore(playlist, page, pages)));
        if (editable) {
            inventory.setItem(ADD, item(Material.WRITABLE_BOOK, Messages.ADD_SONG_NAME, Messages.ADD_SONG_LORE));
            inventory.setItem(RENAME, item(Material.NAME_TAG, Messages.RENAME_NAME, Messages.RENAME_LORE));
            inventory.setItem(DELETE, item(Material.LAVA_BUCKET, Messages.DELETE_NAME, Messages.DELETE_LORE));
        }
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        PlaylistService service = plugin.playlistService();
        if (!plugin.playlists().exists(playlist)) {
            player.sendMessage(Messages.PLAYLIST_GONE);
            later(() -> new PlaylistsMenu(plugin, 0).open(player));
            return;
        }

        SavedSong song = shown.get(slot);
        if (song != null) {
            player.playSound(Messages.SOUND_CLICK);
            if (click.isRightClick()) {
                if (!service.canEdit(player, playlist)) return;
                service.removeSong(player, playlist, song);
                render(player);
            } else {
                service.playSong(player, song, click.isShiftClick());
            }
            return;
        }

        boolean editable = service.canEdit(player, playlist);
        switch (slot) {
            case BACK -> later(() -> new PlaylistsMenu(plugin, 0).open(player));
            case PLAY -> service.play(player, playlist, false);
            case SHUFFLE -> service.play(player, playlist, true);
            case PREVIOUS -> {
                if (page == 0) return;
                page--;
                render(player);
            }
            case NEXT -> {
                if (page >= pages - 1) return;
                page++;
                render(player);
            }
            case ADD -> {
                if (!editable) return;
                if (click.isRightClick()) {
                    player.closeInventory();
                    plugin.menuListener().prompt(player, Messages.addSongPrompt(playlist),
                            text -> service.addQuery(player, playlist, text));
                } else {
                    service.addCurrent(player, playlist);
                    render(player);
                }
            }
            case RENAME -> {
                if (!editable) return;
                later(() -> AnvilInput.open(plugin, player, Messages.ANVIL_RENAME_TITLE, Material.NAME_TAG, playlist.name(),
                        name -> {
                            service.rename(player, playlist, name.trim());
                            new PlaylistMenu(plugin, playlist, page).open(player);
                        },
                        () -> new PlaylistMenu(plugin, playlist, page).open(player)));
            }
            case DELETE -> {
                if (!editable) return;
                later(() -> new ConfirmDeleteMenu(plugin, playlist).open(player));
            }
            default -> {
                return;
            }
        }
        player.playSound(Messages.SOUND_CLICK);
    }
}
