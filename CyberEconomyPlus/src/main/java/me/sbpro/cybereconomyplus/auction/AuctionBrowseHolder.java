package me.sbpro.cybereconomyplus.auction;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.Settings;
import me.sbpro.cybereconomyplus.util.MenuItems;

/**
 * /ah: 45 listings per page, controls along the bottom row.
 * Previous (45) | Sort (47) | Filter (48) | Info/refresh (49) | Search (50) | Your Items (51) | Next (53)
 */
public final class AuctionBrowseHolder implements AuctionMenu {

    public static final int SIZE = 54;
    public static final int PAGE_SIZE = Settings.AUCTION_PAGE_SIZE;

    public static final int PREVIOUS_SLOT = 45;
    public static final int SORT_SLOT = 47;
    public static final int FILTER_SLOT = 48;
    public static final int INFO_SLOT = 49;
    public static final int SEARCH_SLOT = 50;
    public static final int ITEMS_SLOT = 51;
    public static final int NEXT_SLOT = 53;
    private static final int[] FILLER_SLOTS = {46, 52};

    private final AuctionManager manager;
    private final Player player;
    private final AuctionSession session;
    private final Inventory inventory;
    private final Map<Integer, UUID> slots = new HashMap<>();
    private int pages;

    private AuctionBrowseHolder(AuctionManager manager, Player player) {
        this.manager = manager;
        this.player = player;
        this.session = manager.session(player);

        pages = pageCount(manager.browse(session).size());
        session.page = Math.max(0, Math.min(session.page, pages - 1));
        this.inventory = Bukkit.createInventory(this, SIZE, Messages.auctionMenuTitle(session.page + 1, pages));
        render();
    }

    public static void open(AuctionManager manager, Player player) {
        player.openInventory(new AuctionBrowseHolder(manager, player).getInventory());
    }

    private static int pageCount(int listings) {
        return Math.max(1, (listings + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    @Override
    public void render() {
        List<AuctionListing> listings = manager.browse(session);
        pages = pageCount(listings.size());
        int page = Math.max(0, Math.min(session.page, pages - 1));
        long now = System.currentTimeMillis();

        slots.clear();
        for (int slot = 0; slot < PAGE_SIZE; slot++) {
            int index = page * PAGE_SIZE + slot;
            if (index >= listings.size()) {
                inventory.setItem(slot, null);
                continue;
            }

            AuctionListing listing = listings.get(index);
            boolean own = listing.seller().equals(player.getUniqueId());
            inventory.setItem(slot, MenuItems.withExtraLore(listing.item(),
                    Messages.auctionListingLore(listing.price(), listing.sellerName(), listing.expiresAt() - now, own)));
            slots.put(slot, listing.id());
        }

        if (listings.isEmpty()) {
            inventory.setItem(22, MenuItems.item(Material.BARRIER, Messages.auctionEmptyName(), Messages.auctionEmptyLore()));
        }

        for (int slot : FILLER_SLOTS) inventory.setItem(slot, MenuItems.filler());

        inventory.setItem(PREVIOUS_SLOT, page > 0
                ? MenuItems.item(Material.ARROW, Messages.auctionPreviousName(), List.of())
                : MenuItems.filler());
        inventory.setItem(NEXT_SLOT, page < pages - 1
                ? MenuItems.item(Material.ARROW, Messages.auctionNextName(), List.of())
                : MenuItems.filler());

        inventory.setItem(SORT_SLOT, MenuItems.item(Material.CAULDRON, Messages.auctionSortName(), Messages.auctionSortLore(session.sort)));
        inventory.setItem(FILTER_SLOT, MenuItems.item(session.category.icon(), Messages.auctionFilterName(), Messages.auctionFilterLore(session.category)));
        inventory.setItem(INFO_SLOT, MenuItems.item(Material.GOLD_INGOT, Messages.auctionInfoName(),
                Messages.auctionInfoLore(manager.plugin().economy().getBalance(player), manager.activeCount())));
        inventory.setItem(SEARCH_SLOT, MenuItems.item(Material.OAK_SIGN, Messages.auctionSearchName(), Messages.auctionSearchLore(session.search)));

        int active = manager.activeCount(player.getUniqueId());
        int expired = manager.playerListings(player.getUniqueId()).size() - active;
        inventory.setItem(ITEMS_SLOT, MenuItems.item(Material.CHEST, Messages.auctionYourItemsName(),
                Messages.auctionYourItemsLore(active, expired, AuctionManager.listingLimit(player))));
    }

    /** The listing shown in a slot, or null. */
    public UUID listingAt(int slot) {
        return slots.get(slot);
    }

    public AuctionSession session() {
        return session;
    }

    public int pages() {
        return pages;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
