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
import me.sbpro.cybervoicechatmusic.util.AnvilInput;

/** 54-slot list of every playlist: 45 per page, controls on the bottom row. */
public class PlaylistsMenu extends MusicMenu {

    private static final int PAGE_SIZE = 45;
    private static final int BACK = 45, PREVIOUS = 48, INFO = 49, NEXT = 50, CREATE = 53;

    private int page;
    private int pages = 1;
    private final Map<Integer, Playlist> shown = new HashMap<>();

    public PlaylistsMenu(CyberVoiceChatMusic plugin, int page) {
        super(plugin, 54, Messages.PLAYLISTS_TITLE);
        this.page = page;
    }

    @Override
    public void render(Player viewer) {
        PlaylistService service = plugin.playlistService();
        List<Playlist> playlists = plugin.playlists().all();
        pages = Math.max(1, (playlists.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.clamp(page, 0, pages - 1);

        inventory.clear();
        shown.clear();
        for (int i = 0; i < PAGE_SIZE; i++) {
            int index = page * PAGE_SIZE + i;
            if (index >= playlists.size()) break;
            Playlist playlist = playlists.get(index);
            boolean editable = service.canEdit(viewer, playlist);
            shown.put(i, playlist);
            inventory.setItem(i, item(editable ? Material.WRITABLE_BOOK : Material.BOOK,
                    Messages.playlistItemName(playlist), Messages.playlistItemLore(playlist)));
        }

        for (int slot = PAGE_SIZE; slot < 54; slot++) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, Messages.FILLER_NAME, List.of()));
        }
        inventory.setItem(BACK, item(Material.ARROW, Messages.BACK_NAME, List.of()));
        if (page > 0) inventory.setItem(PREVIOUS, item(Material.PAPER, Messages.PREVIOUS_PAGE_NAME, List.of()));
        if (page < pages - 1) inventory.setItem(NEXT, item(Material.PAPER, Messages.NEXT_PAGE_NAME, List.of()));
        inventory.setItem(INFO, item(Material.CHISELED_BOOKSHELF, Messages.playlistsInfoName(playlists.size()),
                Messages.playlistsInfoLore(page, pages)));
        if (service.canCreate(viewer)) {
            inventory.setItem(CREATE, item(Material.LIME_DYE, Messages.CREATE_PLAYLIST_NAME, Messages.CREATE_PLAYLIST_LORE));
        }
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        Playlist playlist = shown.get(slot);
        if (playlist != null) {
            player.playSound(Messages.SOUND_CLICK);
            if (click.isRightClick()) {
                later(() -> new PlaylistMenu(plugin, playlist, 0).open(player));
            } else {
                plugin.playlistService().play(player, playlist, click.isShiftClick());
            }
            return;
        }

        switch (slot) {
            case BACK -> later(() -> new MainMenu(plugin).open(player));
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
            case CREATE -> {
                if (!plugin.playlistService().canCreate(player)) return;
                askCreate(plugin, player, created -> new PlaylistMenu(plugin, created, 0).open(player),
                        () -> new PlaylistsMenu(plugin, page).open(player));
            }
            default -> {
                return;
            }
        }
        player.playSound(Messages.SOUND_CLICK);
    }

    /** Anvil for a new playlist's name. {@code onCreated} gets the playlist; otherwise {@code back} runs. */
    static void askCreate(CyberVoiceChatMusic plugin, Player player, java.util.function.Consumer<Playlist> onCreated, Runnable back) {
        org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> AnvilInput.open(plugin, player, Messages.ANVIL_PLAYLIST_NAME,
                Material.WRITABLE_BOOK, "",
                name -> {
                    Playlist created = plugin.playlistService().create(player, name.trim());
                    if (created != null) onCreated.accept(created);
                    else back.run();
                },
                back));
    }
}
