package me.sbpro.cybervoicechatmusic.menu;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.music.MusicController.SearchProvider;
import me.sbpro.cybervoicechatmusic.music.SearchResult;
import me.sbpro.cybervoicechatmusic.playlist.SavedSong;

/** 54-slot search results: up to 45 songs, then back / info / search the other site. */
public class SearchMenu extends MusicMenu {

    public static final int RESULT_SLOTS = 45;
    private static final int BACK = 45, INFO = 49, SWITCH = 53;

    private final String query;
    private final SearchProvider provider;
    private final List<SearchResult> results;

    public SearchMenu(CyberVoiceChatMusic plugin, String query, SearchProvider provider, List<SearchResult> results) {
        super(plugin, 54, Messages.SEARCH_TITLE);
        this.query = query;
        this.provider = provider;
        this.results = List.copyOf(results.subList(0, Math.min(RESULT_SLOTS, results.size())));
    }

    @Override
    public void render(Player viewer) {
        inventory.clear();
        for (int i = 0; i < results.size(); i++) {
            SearchResult result = results.get(i);
            Material icon = result.isSpotify() ? Material.MUSIC_DISC_CAT : Material.MUSIC_DISC_BLOCKS;
            inventory.setItem(i, item(icon, Messages.resultName(result), Messages.resultLore(result, canSave(viewer))));
        }

        for (int slot = RESULT_SLOTS; slot < 54; slot++) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, Messages.FILLER_NAME, List.of()));
        }
        inventory.setItem(BACK, item(Material.ARROW, Messages.BACK_NAME, List.of()));
        inventory.setItem(INFO, item(Material.SPYGLASS, Messages.searchInfoName(query),
                Messages.searchInfoLore(plugin.controller().providerName(provider), results.size())));

        SearchProvider other = otherProvider();
        if (other != null) {
            inventory.setItem(SWITCH, item(other == SearchProvider.SPOTIFY ? Material.EMERALD : Material.SPYGLASS,
                    Messages.switchProviderName(plugin.controller().providerName(other)), Messages.SWITCH_PROVIDER_LORE));
        }
    }

    private boolean canSave(Player player) {
        return plugin.playlistService().canCreate(player) || !plugin.playlistService().editable(player).isEmpty();
    }

    /** The other site to search, or null if Spotify search isn't set up. */
    private SearchProvider otherProvider() {
        if (provider == SearchProvider.SPOTIFY) return SearchProvider.SOURCE;
        return plugin.spotify().canSearch() ? SearchProvider.SPOTIFY : null;
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        if (slot < results.size()) {
            player.playSound(Messages.SOUND_CLICK);
            SearchResult result = results.get(slot);
            if (click.isRightClick() && !click.isShiftClick()) {
                // Right-click: save to a playlist
                if (!canSave(player)) return;
                later(() -> PlaylistPickerMenu.show(plugin, player, List.of(SavedSong.of(result)), () -> open(player)));
                return;
            }
            plugin.controller().queueResult(player, result, click.isShiftClick());
            return;
        }
        switch (slot) {
            case BACK -> later(() -> new MainMenu(plugin).open(player));
            case SWITCH -> {
                SearchProvider other = otherProvider();
                if (other == null) return;
                player.closeInventory();
                plugin.controller().search(player, query, other);
            }
            default -> {
                return;
            }
        }
        player.playSound(Messages.SOUND_CLICK);
    }
}
