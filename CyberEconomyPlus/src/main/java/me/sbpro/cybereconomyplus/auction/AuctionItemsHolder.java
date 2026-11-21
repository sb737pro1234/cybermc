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
import me.sbpro.cybereconomyplus.util.MenuItems;

/** Your Items: your active listings (click to cancel) and expired ones (click to reclaim). */
public final class AuctionItemsHolder implements AuctionMenu {

    public static final int SIZE = 54;
    public static final int PAGE_SIZE = 45;
    public static final int PREVIOUS_SLOT = 45;
    public static final int BACK_SLOT = 49;
    public static final int NEXT_SLOT = 53;
    private static final int[] FILLER_SLOTS = {46, 47, 48, 50, 51, 52};

    private final AuctionManager manager;
    private final Player player;
    private final AuctionSession session;
    private final Inventory inventory;
    private final Map<Integer, UUID> slots = new HashMap<>();
    private int pages = 1;

    private AuctionItemsHolder(AuctionManager manager, Player player) {
        this.manager = manager;
        this.player = player;
        this.session = manager.session(player);
        this.inventory = Bukkit.createInventory(this, SIZE, Messages.auctionYourItemsTitle());
        render();
    }

    public static void open(AuctionManager manager, Player player) {
        player.openInventory(new AuctionItemsHolder(manager, player).getInventory());
    }

    @Override
    public void render() {
        List<AuctionListing> listings = manager.playerListings(player.getUniqueId());
        pages = Math.max(1, (listings.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        session.itemsPage = Math.max(0, Math.min(session.itemsPage, pages - 1));
        int page = session.itemsPage;
        long now = System.currentTimeMillis();

        // Empty slots: gray = free listing slots you can still use, red = locked (needs a higher rank)
        int limit = AuctionManager.listingLimit(player);
        int free = Math.max(0, limit - manager.activeCount(player.getUniqueId()));
        int emptyShown = 0;

        slots.clear();
        for (int slot = 0; slot < PAGE_SIZE; slot++) {
            int index = page * PAGE_SIZE + slot;
            if (index >= listings.size()) {
                // Free slots on earlier pages count too, so the gray ones carry on across pages
                int emptyIndex = Math.max(0, page * PAGE_SIZE - listings.size()) + emptyShown++;
                inventory.setItem(slot, emptyIndex < free
                        ? MenuItems.item(Material.GRAY_STAINED_GLASS_PANE, Messages.auctionFreeSlotName(), Messages.auctionFreeSlotLore(limit))
                        : MenuItems.item(Material.RED_STAINED_GLASS_PANE, Messages.auctionLockedSlotName(), Messages.auctionLockedSlotLore(limit)));
                continue;
            }

            AuctionListing listing = listings.get(index);
            inventory.setItem(slot, MenuItems.withExtraLore(listing.item(), listing.isActive(now)
                    ? Messages.auctionActiveLore(listing.price(), listing.expiresAt() - now)
                    : Messages.auctionExpiredLore(listing.price())));
            slots.put(slot, listing.id());
        }

        for (int slot : FILLER_SLOTS) inventory.setItem(slot, MenuItems.filler());
        inventory.setItem(PREVIOUS_SLOT, page > 0
                ? MenuItems.item(Material.ARROW, Messages.auctionPreviousName(), List.of())
                : MenuItems.filler());
        inventory.setItem(NEXT_SLOT, page < pages - 1
                ? MenuItems.item(Material.ARROW, Messages.auctionNextName(), List.of())
                : MenuItems.filler());
        inventory.setItem(BACK_SLOT, MenuItems.item(Material.BARRIER, Messages.auctionBackName(), Messages.auctionBackLore()));
    }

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
