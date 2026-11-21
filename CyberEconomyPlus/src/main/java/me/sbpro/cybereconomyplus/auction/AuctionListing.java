package me.sbpro.cybereconomyplus.auction;

import java.util.UUID;

import org.bukkit.inventory.ItemStack;

/** One auction house listing. Expired listings stay until the seller reclaims them. */
public record AuctionListing(
        UUID id,
        UUID seller,
        String sellerName,
        ItemStack item,
        double price,
        long listedAt,
        long expiresAt,
        boolean expired
) {

    /** Listed, not expired yet and still within its time. */
    public boolean isActive(long now) {
        return !expired && now < expiresAt;
    }

    public AuctionListing asExpired() {
        return new AuctionListing(id, seller, sellerName, item, price, listedAt, expiresAt, true);
    }
}
