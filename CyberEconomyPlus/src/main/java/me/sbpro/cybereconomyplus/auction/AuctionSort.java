package me.sbpro.cybereconomyplus.auction;

import java.util.Comparator;

/** Browse menu sort orders, cycled with the Sort button. */
public enum AuctionSort {

    NEWEST("Recently Listed", Comparator.comparingLong(AuctionListing::listedAt).reversed()),
    ENDING_SOON("Ending Soon", Comparator.comparingLong(AuctionListing::expiresAt)),
    LOWEST_PRICE("Lowest Price", Comparator.comparingDouble(AuctionListing::price)),
    HIGHEST_PRICE("Highest Price", Comparator.comparingDouble(AuctionListing::price).reversed());

    private final String displayName;
    private final Comparator<AuctionListing> comparator;

    AuctionSort(String displayName, Comparator<AuctionListing> comparator) {
        this.displayName = displayName;
        this.comparator = comparator;
    }

    public String displayName() {
        return displayName;
    }

    public Comparator<AuctionListing> comparator() {
        return comparator;
    }

    public AuctionSort next() {
        AuctionSort[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
