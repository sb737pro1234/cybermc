package me.sbpro.cybereconomyplus;

import java.util.Set;

import org.bukkit.GameMode;

/**
 * Fixed plugin settings (there is no config.yml).
 * Trade values match the old AxTrade config, auction values match the old DonutAuction config.
 */
public final class Settings {

    private Settings() {}

    // =============================================================
    // Trade
    // =============================================================

    /** trade-confirm-seconds: countdown after both players accept. */
    public static final int TRADE_CONFIRM_SECONDS = 5;

    /** trade-request-expire-seconds */
    public static final int TRADE_REQUEST_EXPIRE_SECONDS = 120;

    /** disallowed-gamemodes: players in these can't send or accept trades. */
    public static final Set<GameMode> TRADE_DISALLOWED_GAMEMODES = Set.of(GameMode.SPECTATOR);

    /**
     * abort.move / abort.interact / abort.command: moving, interacting or running a command cancels the trade.
     * Ignored for this long after the menu opens (or reopens after typing an amount), like AxTrade.
     */
    public static final long TRADE_ABORT_GRACE_MILLIS = 1000L;

    // trade-max-distance: -1 (any distance), shift-click-send-request: false, enable-trade-summaries: false,
    // prevent-adding-items-when-inventory-full: true, disallow-same-ip-trade: false,
    // static-accept-item-amount: false - built into the trade code. Trades are items only (no money).

    // =============================================================
    // Auction
    // =============================================================

    /** storage: SQLite file in the plugin folder. */
    public static final String AUCTION_DATABASE_FILE = "auctions.db";

    /** How long a listing lasts: 7 days. */
    public static final long AUCTION_LISTING_DURATION_HOURS = 7 * 24;

    /** auction.browse-page-size */
    public static final int AUCTION_PAGE_SIZE = 45;

    /** auction.expired-scan-interval-seconds */
    public static final long AUCTION_EXPIRED_SCAN_SECONDS = 60;

    /** auction.min-price */
    public static final double AUCTION_MIN_PRICE = 1;

    /** Highest listing price: 1 trillion. */
    public static final double AUCTION_MAX_PRICE = 1.0E12;

    /** Active listings a player can have without a listings permission. */
    public static final int AUCTION_DEFAULT_LISTINGS = 9;

    /**
     * Extra listing limits, highest first. Permission cyber.auction.listings.&lt;n&gt; allows n active listings
     * (Knight 18, Lord 27, King 36, Cyber 45).
     */
    public static final int[] AUCTION_LISTING_LIMITS = {45, 36, 27, 18};

    // =============================================================
    // Withdraw
    // =============================================================

    /** Smallest amount that can be withdrawn into a money note. */
    public static final double WITHDRAW_MIN_AMOUNT = 1;
}
