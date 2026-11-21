package me.sbpro.cybereconomyplus.auction;

/** A player's browse settings (kept until they leave, so reopening /ah remembers sort and filter). */
public final class AuctionSession {

    int page;
    int itemsPage;
    AuctionSort sort = AuctionSort.NEWEST;
    AuctionCategory category = AuctionCategory.ALL;
    String search = "";
}
