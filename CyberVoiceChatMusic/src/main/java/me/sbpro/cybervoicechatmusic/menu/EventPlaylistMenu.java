package me.sbpro.cybervoicechatmusic.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.events.VoiceEvent;
import me.sbpro.cybervoicechatmusic.playlist.Playlist;

/** 54-slot "which playlist should this event loop?" menu. Left = in order, right = shuffled, bottom = none. */
public class EventPlaylistMenu extends MusicMenu {

    private static final int SLOTS = 45;
    private static final int BACK = 45, NONE = 49;

    private final VoiceEvent event;
    private final Map<Integer, Playlist> shown = new HashMap<>();

    public EventPlaylistMenu(CyberVoiceChatMusic plugin, VoiceEvent event) {
        super(plugin, 54, Messages.eventPlaylistTitle(event));
        this.event = event;
    }

    @Override
    public void render(Player viewer) {
        List<Playlist> playlists = plugin.playlists().all();
        inventory.clear();
        shown.clear();
        for (int i = 0; i < Math.min(SLOTS, playlists.size()); i++) {
            Playlist playlist = playlists.get(i);
            shown.put(i, playlist);
            boolean selected = playlist.name().equalsIgnoreCase(event.playlistName() == null ? "" : event.playlistName());
            inventory.setItem(i, item(selected ? Material.ENCHANTED_BOOK : Material.BOOK, Messages.playlistItemName(playlist),
                    Messages.eventPlaylistChoiceLore(playlist, selected, event.shuffle())));
        }

        for (int slot = SLOTS; slot < 54; slot++) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, Messages.FILLER_NAME, List.of()));
        }
        inventory.setItem(BACK, item(Material.ARROW, Messages.BACK_NAME, List.of()));
        inventory.setItem(NONE, item(Material.BARRIER, Messages.EVENT_NO_PLAYLIST_NAME, Messages.EVENT_NO_PLAYLIST_LORE));
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        Playlist playlist = shown.get(slot);
        if (playlist != null) {
            player.playSound(Messages.SOUND_CLICK);
            plugin.eventService().setPlaylist(player, event, playlist.name(), click.isRightClick());
            later(() -> new EventsMenu(plugin).open(player));
            return;
        }
        switch (slot) {
            case BACK -> later(() -> new EventsMenu(plugin).open(player));
            case NONE -> {
                plugin.eventService().setPlaylist(player, event, null, false);
                later(() -> new EventsMenu(plugin).open(player));
            }
            default -> {
                return;
            }
        }
        player.playSound(Messages.SOUND_CLICK);
    }
}
