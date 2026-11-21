package me.sbpro.cybereconomyplus.auction;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;

import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.util.MenuItems;

/** Confirm purchase: cancel (10) | item (13) | confirm (16). */
public final class AuctionConfirmHolder implements AuctionMenu {

    public static final int SIZE = 27;
    public static final int CANCEL_SLOT = 10;
    public static final int ITEM_SLOT = 13;
    public static final int CONFIRM_SLOT = 16;

    private final AuctionManager manager;
    private final UUID listingId;
    private final Inventory inventory;

    public AuctionConfirmHolder(AuctionManager manager, UUID listingId) {
        this.manager = manager;
        this.listingId = listingId;
        this.inventory = Bukkit.createInventory(this, SIZE, Messages.auctionConfirmTitle());

        for (int slot = 0; slot < SIZE; slot++) inventory.setItem(slot, MenuItems.filler());
        render();
    }

    @Override
    public void render() {
        AuctionListing listing = manager.listing(listingId);
        if (listing == null) return;

        long timeLeft = listing.expiresAt() - System.currentTimeMillis();
        inventory.setItem(CANCEL_SLOT, MenuItems.item(Material.RED_STAINED_GLASS_PANE,
                Messages.auctionCancelName(), Messages.auctionCancelLore()));
        inventory.setItem(ITEM_SLOT, MenuItems.withExtraLore(listing.item(),
                Messages.auctionListingLore(listing.price(), listing.sellerName(), timeLeft, false)));
        inventory.setItem(CONFIRM_SLOT, MenuItems.item(Material.LIME_STAINED_GLASS_PANE,
                Messages.auctionConfirmName(), Messages.auctionConfirmLore(listing.price())));
    }

    public UUID listingId() {
        return listingId;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
