package me.sbpro.cybervoicechatmusic.menu;

import java.util.List;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.audio.QueueEntry;

/** Base for the music menus. {@link MenuListener} sends clicks in the top inventory to {@link #click}. */
public abstract class MusicMenu implements InventoryHolder {

    protected final CyberVoiceChatMusic plugin;
    protected final Inventory inventory;

    protected MusicMenu(CyberVoiceChatMusic plugin, int size, Component title) {
        this.plugin = plugin;
        this.inventory = Bukkit.createInventory(this, size, title);
    }

    /** Draws the items for this viewer. */
    public abstract void render(Player viewer);

    public abstract void click(Player player, int slot, ClickType click);

    /** True if the menu should be redrawn every second while open (progress bars etc.). */
    public boolean liveRefresh() {
        return false;
    }

    public void open(Player player) {
        render(player);
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    protected void fill() {
        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, Messages.FILLER_NAME, List.of());
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
    }

    protected static ItemStack item(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        item.setItemMeta(meta);
        return item;
    }

    /** A music disc that hints where the song is from. */
    protected static Material disc(QueueEntry entry) {
        return entry == null ? Material.JUKEBOX : disc(entry.sourceName());
    }

    protected static Material disc(String sourceName) {
        return switch (sourceName) {
            case "Spotify" -> Material.MUSIC_DISC_CAT;
            case "YouTube" -> Material.MUSIC_DISC_CHIRP;
            case "SoundCloud" -> Material.MUSIC_DISC_BLOCKS;
            default -> Material.MUSIC_DISC_13;
        };
    }

    /** Runs next tick (opening menus/anvils straight from a click event can misbehave). */
    protected void later(Runnable task) {
        Bukkit.getScheduler().runTask(plugin, task);
    }
}
