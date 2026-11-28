package me.sbpro.cybervoicechatmusic.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import de.maxhenkel.voicechat.api.Group;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.audio.GroupPlayer;
import me.sbpro.cybervoicechatmusic.audio.QueueEntry;
import me.sbpro.cybervoicechatmusic.playlist.SavedSong;

/** 54-slot queue menu: 45 songs per page, controls on the bottom row. */
public class QueueMenu extends MusicMenu {

    private static final int PAGE_SIZE = 45;
    private static final int BACK = 45, PREVIOUS = 48, NOW_PLAYING = 49, NEXT = 50, SHUFFLE = 52, CLEAR = 53;

    private int page;
    private int pages = 1;
    /** What each slot showed when last drawn, so clicks act on that exact song even if the queue moved. */
    private final Map<Integer, QueueEntry> shown = new HashMap<>();

    private QueueMenu(CyberVoiceChatMusic plugin, int page, int pages) {
        super(plugin, 54, Messages.queueTitle(page, pages));
        this.page = page;
    }

    @Override
    public boolean liveRefresh() {
        return true;
    }

    @Override
    public void render(Player viewer) {
        Group group = plugin.controller().group(viewer);
        GroupPlayer music = group == null ? null : plugin.musicManager().find(group.getId());
        List<QueueEntry> queue = music == null ? List.of() : music.queue();
        QueueEntry current = music == null ? null : music.current();

        pages = Math.max(1, (queue.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.clamp(page, 0, pages - 1);

        inventory.clear();
        shown.clear();
        boolean canSave = canSave(viewer);
        for (int i = 0; i < PAGE_SIZE; i++) {
            int index = page * PAGE_SIZE + i;
            if (index >= queue.size()) break;
            QueueEntry entry = queue.get(index);
            shown.put(i, entry);
            inventory.setItem(i, item(disc(entry), Messages.queueEntryName(index + 1, entry), Messages.queueEntryLore(entry, canSave)));
        }

        // Bottom row
        for (int slot = PAGE_SIZE; slot < 54; slot++) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, Messages.FILLER_NAME, List.of()));
        }
        inventory.setItem(BACK, item(Material.ARROW, Messages.BACK_NAME, List.of()));
        if (page > 0) inventory.setItem(PREVIOUS, item(Material.PAPER, Messages.PREVIOUS_PAGE_NAME, List.of()));
        if (page < pages - 1) inventory.setItem(NEXT, item(Material.PAPER, Messages.NEXT_PAGE_NAME, List.of()));
        inventory.setItem(NOW_PLAYING, item(disc(current), Messages.nowPlayingName(current),
                Messages.nowPlayingLore(current, music == null ? 0 : music.position(),
                        music != null && music.isPaused(), queue.size(), group != null)));
        inventory.setItem(SHUFFLE, item(Material.HOPPER, Messages.SHUFFLE_NAME, Messages.SHUFFLE_LORE));
        inventory.setItem(CLEAR, item(Material.CAULDRON, Messages.CLEAR_NAME, Messages.clearLore(queue.size())));
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        QueueEntry entry = shown.get(slot);
        if (entry != null) {
            if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
                // Q: save to a playlist
                if (!canSave(player)) return;
                player.playSound(Messages.SOUND_CLICK);
                int returnPage = page;
                later(() -> PlaylistPickerMenu.show(plugin, player, List.of(SavedSong.of(entry)),
                        () -> show(plugin, player, returnPage)));
                return;
            }
            if (click.isShiftClick()) {
                plugin.controller().skipTo(player, entry);
            } else if (click.isRightClick()) {
                plugin.controller().remove(player, entry);
            } else {
                plugin.controller().moveToFront(player, entry);
            }
        } else {
            switch (slot) {
                case BACK -> {
                    later(() -> new MainMenu(plugin).open(player));
                    player.playSound(Messages.SOUND_CLICK);
                    return;
                }
                case PREVIOUS -> {
                    if (page == 0) return;
                    reopen(player, page - 1);
                    return;
                }
                case NEXT -> {
                    if (page >= pages - 1) return;
                    reopen(player, page + 1);
                    return;
                }
                case SHUFFLE -> plugin.controller().shuffle(player);
                case CLEAR -> plugin.controller().clear(player);
                default -> {
                    return;
                }
            }
        }
        player.playSound(Messages.SOUND_CLICK);
        render(player);
    }

    /** The title shows the page number, so changing page opens a new inventory. */
    private void reopen(Player player, int newPage) {
        player.playSound(Messages.SOUND_CLICK);
        later(() -> show(plugin, player, newPage));
    }

    private boolean canSave(Player player) {
        return plugin.playlistService().canCreate(player) || !plugin.playlistService().editable(player).isEmpty();
    }

    /** Opens the queue at a page, with "(page/pages)" in the title. */
    public static void show(CyberVoiceChatMusic plugin, Player player, int page) {
        GroupPlayer music = plugin.controller().find(player);
        int size = music == null ? 0 : music.queueSize();
        int pages = Math.max(1, (size + PAGE_SIZE - 1) / PAGE_SIZE);
        int clamped = Math.clamp(page, 0, pages - 1);
        new QueueMenu(plugin, clamped, pages).open(player);
    }
}
