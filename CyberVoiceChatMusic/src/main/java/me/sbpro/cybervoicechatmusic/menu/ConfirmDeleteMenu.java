package me.sbpro.cybervoicechatmusic.menu;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.playlist.Playlist;

/** 27-slot "delete this playlist?" menu: red pane 10 cancels, playlist 13, green pane 16 confirms. */
public class ConfirmDeleteMenu extends MusicMenu {

    private static final int CANCEL = 10, PLAYLIST = 13, CONFIRM = 16;

    private final Playlist playlist;

    public ConfirmDeleteMenu(CyberVoiceChatMusic plugin, Playlist playlist) {
        super(plugin, 27, Messages.CONFIRM_DELETE_TITLE);
        this.playlist = playlist;
    }

    @Override
    public void render(Player viewer) {
        fill();
        inventory.setItem(CANCEL, item(Material.RED_STAINED_GLASS_PANE, Messages.CANCEL_NAME, Messages.CANCEL_DELETE_LORE));
        inventory.setItem(PLAYLIST, item(Material.WRITABLE_BOOK, Messages.playlistItemName(playlist), Messages.playlistItemLore(playlist)));
        inventory.setItem(CONFIRM, item(Material.LIME_STAINED_GLASS_PANE, Messages.CONFIRM_NAME, Messages.confirmDeleteLore(playlist)));
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        switch (slot) {
            case CANCEL -> later(() -> new PlaylistMenu(plugin, playlist, 0).open(player));
            case CONFIRM -> {
                plugin.playlistService().delete(player, playlist);
                later(() -> new PlaylistsMenu(plugin, 0).open(player));
            }
            default -> {
                return;
            }
        }
        player.playSound(Messages.SOUND_CLICK);
    }
}
