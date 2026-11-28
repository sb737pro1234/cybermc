package me.sbpro.cyberserverutils.commands.laggychunks;

import java.util.List;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import me.sbpro.cyberserverutils.Messages;

/**
 * 54-slot /laggychunks menu: 45 chunks per page (most entities first, every world), bottom row previous (45),
 * refresh (48), info (49), next (53). Clicking a chunk teleports there.
 */
public final class LaggyChunksMenuHolder implements InventoryHolder {

    public static final int PAGE_SIZE = 45;
    public static final int PREVIOUS_SLOT = 45;
    public static final int REFRESH_SLOT = 48;
    public static final int INFO_SLOT = 49;
    public static final int NEXT_SLOT = 53;

    private final Inventory inventory;
    private final List<ChunkResult> results;
    private final int threshold;
    private final int page;

    public LaggyChunksMenuHolder(List<ChunkResult> results, int threshold, int page) {
        this.results = results;
        this.threshold = threshold;
        this.page = Math.clamp(page, 0, Math.max(0, pages() - 1));
        this.inventory = Bukkit.createInventory(this, 54, Messages.LAGGY_CHUNKS_TITLE);

        for (int slot = 0; slot < PAGE_SIZE; slot++) {
            ChunkResult result = resultAt(slot);
            if (result != null) {
                inventory.setItem(slot, item(Material.GRASS_BLOCK,
                        Messages.laggyChunkName(this.page * PAGE_SIZE + slot + 1, result.x(), result.z()),
                        Messages.laggyChunkLore(result)));
            }
        }

        if (this.page > 0) {
            inventory.setItem(PREVIOUS_SLOT, item(Material.ARROW, Messages.CHUNKS_MENU_PREVIOUS, List.of()));
        }
        if (this.page < pages() - 1) {
            inventory.setItem(NEXT_SLOT, item(Material.ARROW, Messages.CHUNKS_MENU_NEXT, List.of()));
        }
        inventory.setItem(REFRESH_SLOT, item(Material.CLOCK, Messages.CHUNKS_MENU_REFRESH, Messages.CHUNKS_MENU_REFRESH_LORE));
        inventory.setItem(INFO_SLOT, item(Material.BOOK, Messages.CHUNKS_MENU_INFO_NAME,
                Messages.laggyChunksInfoLore(results.size(), threshold, Bukkit.getOnlinePlayers().size(),
                        this.page + 1, Math.max(1, pages()))));
    }

    private static ItemStack item(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private int pages() {
        return (results.size() + PAGE_SIZE - 1) / PAGE_SIZE;
    }

    public ChunkResult resultAt(int slot) {
        if (slot < 0 || slot >= PAGE_SIZE) {
            return null;
        }
        int index = page * PAGE_SIZE + slot;
        return index < results.size() ? results.get(index) : null;
    }

    public List<ChunkResult> results() {
        return results;
    }

    public int threshold() {
        return threshold;
    }

    public int page() {
        return page;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
