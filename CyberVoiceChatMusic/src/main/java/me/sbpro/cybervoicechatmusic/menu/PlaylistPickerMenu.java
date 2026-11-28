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
import me.sbpro.cybervoicechatmusic.playlist.SavedSong;

/** 54-slot "save to which playlist?" menu: the viewer's editable playlists, plus a new-playlist button. */
public class PlaylistPickerMenu extends MusicMenu {

    private static final int SLOTS = 45;
    private static final int BACK = 45, INFO = 49, CREATE = 53;

    private final List<SavedSong> songs;
    private final Runnable back;
    private final Map<Integer, Playlist> shown = new HashMap<>();

    /** {@code back} reopens the menu the player came from. */
    public PlaylistPickerMenu(CyberVoiceChatMusic plugin, List<SavedSong> songs, Runnable back) {
        super(plugin, 54, Messages.PICKER_TITLE);
        this.songs = List.copyOf(songs);
        this.back = back;
    }

    /** Opens the picker, or explains why the player can't save songs. */
    public static void show(CyberVoiceChatMusic plugin, Player player, List<SavedSong> songs, Runnable back) {
        if (plugin.playlistService().editable(player).isEmpty() && !plugin.playlistService().canCreate(player)) {
            player.sendMessage(Messages.NO_EDITABLE_PLAYLISTS);
            player.playSound(Messages.SOUND_DENY);
            return;
        }
        new PlaylistPickerMenu(plugin, songs, back).open(player);
    }

    @Override
    public void render(Player viewer) {
        List<Playlist> playlists = plugin.playlistService().editable(viewer);
        inventory.clear();
        shown.clear();
        for (int i = 0; i < Math.min(SLOTS, playlists.size()); i++) {
            Playlist playlist = playlists.get(i);
            shown.put(i, playlist);
            inventory.setItem(i, item(Material.WRITABLE_BOOK, Messages.playlistItemName(playlist), Messages.pickerItemLore(playlist)));
        }

        for (int slot = SLOTS; slot < 54; slot++) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, Messages.FILLER_NAME, List.of()));
        }
        inventory.setItem(BACK, item(Material.ARROW, Messages.BACK_NAME, List.of()));
        inventory.setItem(INFO, item(Material.MUSIC_DISC_CAT, Messages.pickerInfoName(songs), Messages.PICKER_INFO_LORE));
        if (plugin.playlistService().canCreate(viewer)) {
            inventory.setItem(CREATE, item(Material.LIME_DYE, Messages.CREATE_PLAYLIST_NAME, Messages.CREATE_AND_ADD_LORE));
        }
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        Playlist playlist = shown.get(slot);
        if (playlist != null) {
            player.playSound(Messages.SOUND_CLICK);
            plugin.playlistService().addSongs(player, playlist, songs);
            later(back);
            return;
        }
        switch (slot) {
            case BACK -> later(back);
            case CREATE -> {
                if (!plugin.playlistService().canCreate(player)) return;
                PlaylistsMenu.askCreate(plugin, player, created -> {
                    plugin.playlistService().addSongs(player, created, songs);
                    back.run();
                }, () -> new PlaylistPickerMenu(plugin, songs, back).open(player));
            }
            default -> {
                return;
            }
        }
        player.playSound(Messages.SOUND_CLICK);
    }
}
