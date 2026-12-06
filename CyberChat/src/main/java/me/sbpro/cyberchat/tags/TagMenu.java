package me.sbpro.cyberchat.tags;

import me.sbpro.cyberchat.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The /tags menu: 54 slots, every tag as a name tag in the top 5 rows (45 per page, creation order;
 * locked ones are greyed out), and Previous | No Tag | Next on the bottom row.
 * Clicks are handled in {@link TagMenuListener}.
 */
public final class TagMenu implements InventoryHolder {

    public static final int TAGS_PER_PAGE = 45;
    public static final int PREVIOUS_SLOT = 45;
    public static final int NO_TAG_SLOT = 49;
    public static final int NEXT_SLOT = 53;

    private final Inventory inventory;
    private final int page;
    private final int pages;
    private final Map<Integer, String> tagSlots = new HashMap<>();

    private TagMenu(Player player, TagManager manager, int requestedPage) {
        List<Tag> tags = manager.getTags();
        this.pages = Math.max(1, (tags.size() + TAGS_PER_PAGE - 1) / TAGS_PER_PAGE);
        this.page = Math.clamp(requestedPage, 0, pages - 1);
        this.inventory = Bukkit.createInventory(this, 54, Messages.TAGS_MENU_TITLE);

        Tag equipped = manager.getEquipped(player.getUniqueId());
        // A tag they lost the permission for doesn't count as equipped
        if (equipped != null && !player.hasPermission(equipped.permission())) equipped = null;

        int start = page * TAGS_PER_PAGE;
        for (int i = 0; i < TAGS_PER_PAGE && start + i < tags.size(); i++) {
            Tag tag = tags.get(start + i);
            boolean unlocked = player.hasPermission(tag.permission());
            boolean selected = tag.equals(equipped);

            ItemStack item = item(unlocked ? Material.NAME_TAG : Material.GRAY_DYE,
                    Messages.tagItemName(tag, unlocked),
                    Messages.tagItemLore(tag, player.getName(), unlocked, selected));
            if (selected) item.editMeta(meta -> meta.setEnchantmentGlintOverride(true));

            inventory.setItem(i, item);
            tagSlots.put(i, tag.id());
        }

        if (tags.isEmpty()) {
            inventory.setItem(22, item(Material.PAPER, Messages.NO_TAGS_YET, List.of()));
        }

        // Bottom row
        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, Component.empty(), List.of());
        filler.editMeta(meta -> meta.setHideTooltip(true));
        for (int slot = 45; slot < 54; slot++) inventory.setItem(slot, filler);

        if (page > 0) {
            inventory.setItem(PREVIOUS_SLOT, item(Material.ARROW, Messages.PREVIOUS_PAGE,
                    List.of(Messages.pageLore(page, pages))));
        }
        if (page < pages - 1) {
            inventory.setItem(NEXT_SLOT, item(Material.ARROW, Messages.NEXT_PAGE,
                    List.of(Messages.pageLore(page + 2, pages))));
        }

        ItemStack noTag = item(Material.BARRIER, Messages.NO_TAG_NAME, Messages.noTagLore(equipped == null));
        if (equipped == null) noTag.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        inventory.setItem(NO_TAG_SLOT, noTag);
    }

    public static void open(Player player, TagManager manager, int page) {
        player.openInventory(new TagMenu(player, manager, page).getInventory());
    }

    public int page() {
        return page;
    }

    public int pages() {
        return pages;
    }

    /** The id of the tag in that slot, or null. */
    public String tagAt(int slot) {
        return tagSlots.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    private static ItemStack item(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.displayName(name);
            meta.lore(lore);
        });
        return item;
    }
}
