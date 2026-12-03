package me.sbpro.cybereconomy;

import java.util.ArrayList;
import java.util.List;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomy.auction.AuctionCategory;
import me.sbpro.cybereconomy.auction.AuctionSort;
import me.sbpro.cybereconomy.util.MenuItems;
import me.sbpro.cybereconomy.util.MoneyFormat;
import me.sbpro.cybereconomy.util.TimeFormat;

/**
 * All player-facing CyberEconomy text, menu items, colours and sounds.
 * Main text is white, errors are red and highlighted values use {@link #CUSTOM}.
 */
public final class Messages {

    private Messages() {}

    // =============================================================
    // Colours / prefixes
    // =============================================================

    /** Main highlight colour. Current colour: #3B82F6 */
    public static final TextColor CUSTOM = TextColor.color(0x3B82F6);

    public static final Component TRADE_PREFIX = prefix("TRADE");
    public static final Component AUCTION_PREFIX = prefix("AUCTION");
    public static final Component WITHDRAW_PREFIX = prefix("WITHDRAW");
    public static final Component PAY_PREFIX = prefix("PAY");

    private static Component prefix(String name) {
        return Component.text()
                .append(Component.text(name, CUSTOM, TextDecoration.BOLD))
                .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                .build();
    }

    // =============================================================
    // Sounds
    // =============================================================

    public static final Sound SOUND_ERROR = sound("entity.villager.no", 1F);
    public static final Sound SOUND_CLICK = sound("ui.button.click", 1F);
    public static final Sound SOUND_SUCCESS = sound("entity.player.levelup", 1.2F);
    public static final Sound SOUND_REQUEST = sound("entity.experience_orb.pickup", 1F);
    public static final Sound SOUND_COUNTDOWN = sound("block.note_block.hat", 1.5F);
    public static final Sound SOUND_MONEY = sound("entity.experience_orb.pickup", 0.8F);
    public static final Sound SOUND_NOTE = sound("item.book.page_turn", 1F);

    // Shop
    public static final Sound SOUND_SHOP_BUY = sound("entity.experience_orb.pickup", 1F);
    /** Can't afford it, nothing to sell, inventory full, etc. */
    public static final Sound SOUND_SHOP_ERROR = sound("block.note_block.bass", 0.5F);

    private static Sound sound(String key, float pitch) {
        return Sound.sound(Key.key(key), Sound.Source.MASTER, 1F, pitch);
    }

    // =============================================================
    // General
    // =============================================================

    // Standard errors (unprefixed)
    public static final Component PLAYER_ONLY = Component.text(
            "You must be a player to use this command.",
            NamedTextColor.RED
    );

    public static final Component NO_PERMISSION = Component.text(
            "You do not have permission to use this command.",
            NamedTextColor.RED
    );

    /** "16x Diamond" (or the item's custom name). */
    public static Component itemName(ItemStack item) {
        Component name = item.effectiveName().colorIfAbsent(NamedTextColor.WHITE);
        if (item.getAmount() <= 1) return name;
        return Component.text(item.getAmount() + "x ", CUSTOM).append(name);
    }

    private static Component money(double amount) {
        return Component.text(MoneyFormat.format(amount), CUSTOM);
    }

    private static Component loreValue(String label, Component value) {
        return Component.text(label + ": ", NamedTextColor.WHITE).append(value);
    }

    private static Component loreAction(String text) {
        return Component.text("» ", CUSTOM).append(Component.text(text, NamedTextColor.WHITE));
    }

    // =============================================================
    // Trade: commands & requests
    // =============================================================

    public static final Component TRADE_USAGE = TRADE_PREFIX
            .append(Component.text("Usage: ", NamedTextColor.RED))
            .append(Component.text("/trade <player|accept <player>|deny <player>>", CUSTOM));

    public static final Component TRADE_PLAYER_NOT_FOUND = TRADE_PREFIX
            .append(Component.text("That player could not be found.", NamedTextColor.RED));

    public static final Component TRADE_SELF = TRADE_PREFIX
            .append(Component.text("You cannot trade with yourself.", NamedTextColor.RED));

    public static final Component TRADE_YOU_DISABLED = TRADE_PREFIX
            .append(Component.text("You have trade requests turned off. Turn them back on in ", NamedTextColor.RED))
            .append(Component.text("/settings", CUSTOM))
            .append(Component.text(".", NamedTextColor.RED));

    public static final Component TRADE_YOU_BUSY = TRADE_PREFIX
            .append(Component.text("You are already in a trade.", NamedTextColor.RED));

    public static final Component TRADE_YOU_GAMEMODE = TRADE_PREFIX
            .append(Component.text("You cannot trade in this gamemode.", NamedTextColor.RED));

    public static Component tradeTargetGamemode(String name) {
        return TRADE_PREFIX
                .append(Component.text(name, CUSTOM))
                .append(Component.text(" cannot trade in their current gamemode.", NamedTextColor.RED));
    }

    public static Component tradePartnerInventoryFull(String name) {
        return TRADE_PREFIX
                .append(Component.text(name, CUSTOM))
                .append(Component.text("'s inventory cannot hold any more items.", NamedTextColor.RED));
    }

    // Sent by CyberSurvival's /settings toggle
    public static final Component TRADE_TOGGLED_ON = TRADE_PREFIX
            .append(Component.text("Trade requests are now ", NamedTextColor.WHITE))
            .append(Component.text("enabled", NamedTextColor.GREEN))
            .append(Component.text(".", NamedTextColor.WHITE));

    public static final Component TRADE_TOGGLED_OFF = TRADE_PREFIX
            .append(Component.text("Trade requests are now ", NamedTextColor.WHITE))
            .append(Component.text("disabled", NamedTextColor.RED))
            .append(Component.text(".", NamedTextColor.WHITE));

    public static Component tradeTargetDisabled(String name) {
        return TRADE_PREFIX
                .append(Component.text(name, CUSTOM))
                .append(Component.text(" is not accepting trade requests.", NamedTextColor.RED));
    }

    public static Component tradeTargetBusy(String name) {
        return TRADE_PREFIX
                .append(Component.text(name, CUSTOM))
                .append(Component.text(" is already in a trade.", NamedTextColor.RED));
    }

    public static Component tradeAlreadySent(String name) {
        return TRADE_PREFIX
                .append(Component.text("You already sent a trade request to ", NamedTextColor.RED))
                .append(Component.text(name, CUSTOM))
                .append(Component.text(".", NamedTextColor.RED));
    }

    public static Component tradeRequestSent(String name, int expireSeconds) {
        return TRADE_PREFIX
                .append(Component.text("Sent a trade request to ", NamedTextColor.WHITE))
                .append(Component.text(name, CUSTOM))
                .append(Component.text(". It expires in ", NamedTextColor.WHITE))
                .append(Component.text(expireSeconds + "s", CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component tradeRequestReceived(String name) {
        Component accept = Component.text("[ACCEPT]", NamedTextColor.GREEN, TextDecoration.BOLD)
                .hoverEvent(HoverEvent.showText(Component.text("Click to trade with " + name, NamedTextColor.WHITE)))
                .clickEvent(ClickEvent.runCommand("/trade accept " + name));
        Component deny = Component.text("[DENY]", NamedTextColor.RED, TextDecoration.BOLD)
                .hoverEvent(HoverEvent.showText(Component.text("Click to deny " + name + "'s request", NamedTextColor.WHITE)))
                .clickEvent(ClickEvent.runCommand("/trade deny " + name));

        return Component.text("-----------------------------------------------\n", NamedTextColor.DARK_GRAY)
                .append(TRADE_PREFIX)
                .append(Component.text(name, CUSTOM))
                .append(Component.text(" wants to trade with you.\n", NamedTextColor.WHITE))
                .append(accept)
                .append(Component.text("  "))
                .append(deny)
                .append(Component.text("\n-----------------------------------------------", NamedTextColor.DARK_GRAY));
    }

    public static Component tradeNoRequest(String name) {
        return TRADE_PREFIX
                .append(Component.text("You have no trade request from ", NamedTextColor.RED))
                .append(Component.text(name, CUSTOM))
                .append(Component.text(".", NamedTextColor.RED));
    }

    public static Component tradeDenied(String name) {
        return TRADE_PREFIX
                .append(Component.text("Denied ", NamedTextColor.WHITE))
                .append(Component.text(name, CUSTOM))
                .append(Component.text("'s trade request.", NamedTextColor.WHITE));
    }

    public static Component tradeWasDenied(String name) {
        return TRADE_PREFIX
                .append(Component.text(name, CUSTOM))
                .append(Component.text(" denied your trade request.", NamedTextColor.RED));
    }

    public static Component tradeRequestExpired(String name) {
        return TRADE_PREFIX
                .append(Component.text("Your trade request to ", NamedTextColor.WHITE))
                .append(Component.text(name, CUSTOM))
                .append(Component.text(" expired.", NamedTextColor.WHITE));
    }

    // =============================================================
    // Trade: menu
    // =============================================================

    public static Component tradeMenuTitle(String partner) {
        return Component.text("TRADE", CUSTOM, TextDecoration.BOLD)
                .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                .append(Component.text(partner, NamedTextColor.DARK_GRAY));
    }

    public static final Material TRADE_NOT_ACCEPTED_MATERIAL = Material.RED_CONCRETE;
    public static final Material TRADE_ACCEPTED_MATERIAL = Material.LIME_CONCRETE;

    public static Component tradeAcceptName() {
        return Component.text("Accept Trade", NamedTextColor.GREEN, TextDecoration.BOLD);
    }

    public static List<Component> tradeAcceptLore() {
        return List.of(
                Component.text("Happy with the trade?", NamedTextColor.WHITE),
                Component.empty(),
                loreAction("Click to accept.")
        );
    }

    public static Component tradeAcceptedName() {
        return Component.text("Accepted", NamedTextColor.GREEN, TextDecoration.BOLD);
    }

    /** countdown < 0 = waiting for the other player. */
    public static List<Component> tradeAcceptedLore(int countdown) {
        List<Component> lore = new ArrayList<>();
        if (countdown >= 0) {
            lore.add(loreValue("Completing in", Component.text(countdown + "s", CUSTOM)));
        } else {
            lore.add(Component.text("Waiting for the other player.", NamedTextColor.WHITE));
        }
        lore.add(Component.empty());
        lore.add(loreAction("Click to cancel."));
        return lore;
    }

    public static Component tradePartnerStatusName(String partner, boolean accepted) {
        return accepted
                ? Component.text(partner + " has accepted", NamedTextColor.GREEN, TextDecoration.BOLD)
                : Component.text("Waiting for " + partner, NamedTextColor.RED, TextDecoration.BOLD);
    }

    /** countdown > 0 = both accepted and the trade is completing. */
    public static List<Component> tradePartnerStatusLore(String partner, boolean accepted, int countdown) {
        if (!accepted) return List.of(Component.text(partner + " has not accepted yet.", NamedTextColor.WHITE));
        if (countdown > 0) return List.of(loreValue("Completing in", Component.text(countdown + "s", CUSTOM)));
        return List.of(Component.text(partner + " is happy with the trade.", NamedTextColor.WHITE));
    }

    public static Component tradeOwnHeadName() {
        return Component.text("Your Offer", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> tradeOwnHeadLore() {
        return List.of(
                Component.text("Put items in the slots on the left.", NamedTextColor.WHITE),
                Component.text("Items only: money can't be traded.", NamedTextColor.WHITE),
                Component.text("Any change cancels both accepts.", NamedTextColor.WHITE)
        );
    }

    public static Component tradePartnerHeadName(String partner) {
        return Component.text(partner + "'s Offer", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> tradePartnerHeadLore(String partner) {
        return List.of(Component.text(partner + "'s items are on the right.", NamedTextColor.WHITE));
    }

    // =============================================================
    // Trade: results
    // =============================================================

    public static Component tradeCancelled(String partner) {
        return TRADE_PREFIX
                .append(Component.text("The trade with ", NamedTextColor.RED))
                .append(Component.text(partner, CUSTOM))
                .append(Component.text(" was cancelled. Your items were returned.", NamedTextColor.RED));
    }

    /** Trade summaries are off (enable-trade-summaries: false), so this is the only completion message. */
    public static Component tradeCompleted(String partner) {
        return TRADE_PREFIX
                .append(Component.text("Your trade with ", NamedTextColor.WHITE))
                .append(Component.text(partner, CUSTOM))
                .append(Component.text(" is complete.", NamedTextColor.WHITE));
    }

    // =============================================================
    // Auction: commands
    // =============================================================

    public static final Component AUCTION_SELL_USAGE = AUCTION_PREFIX
            .append(Component.text("Usage: ", NamedTextColor.RED))
            .append(Component.text("/ah sell <price>", CUSTOM));

    public static final Component AUCTION_HOLD_ITEM = AUCTION_PREFIX
            .append(Component.text("Hold the item you want to sell in your main hand.", NamedTextColor.RED));

    public static final Component AUCTION_INVALID_PRICE = AUCTION_PREFIX
            .append(Component.text("That is not a valid price.", NamedTextColor.RED));

    public static final Component AUCTION_LIST_FAILED = AUCTION_PREFIX
            .append(Component.text("Your listing could not be saved. You kept your item.", NamedTextColor.RED));

    public static Component auctionPriceTooLow(double min) {
        return AUCTION_PREFIX
                .append(Component.text("Minimum auction price is ", NamedTextColor.RED))
                .append(money(min))
                .append(Component.text(".", NamedTextColor.RED));
    }

    public static Component auctionPriceTooHigh(double max) {
        return AUCTION_PREFIX
                .append(Component.text("The maximum price is ", NamedTextColor.RED))
                .append(money(max))
                .append(Component.text(".", NamedTextColor.RED));
    }

    public static Component auctionMaxListings(int max) {
        return AUCTION_PREFIX
                .append(Component.text("You can only have ", NamedTextColor.RED))
                .append(Component.text(max + " listings", CUSTOM))
                .append(Component.text(" at once.", NamedTextColor.RED));
    }

    public static Component auctionListed(ItemStack item, double price) {
        return AUCTION_PREFIX
                .append(Component.text("Listed ", NamedTextColor.WHITE))
                .append(itemName(item))
                .append(Component.text(" for ", NamedTextColor.WHITE))
                .append(money(price))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    // =============================================================
    // Auction: browse menu
    // =============================================================

    public static Component auctionMenuTitle(int page, int pages) {
        return Component.text("AUCTION HOUSE", CUSTOM, TextDecoration.BOLD)
                .append(Component.text(" (" + page + "/" + pages + ")", NamedTextColor.DARK_GRAY));
    }

    public static List<Component> auctionListingLore(double price, String seller, long timeLeft, boolean own) {
        return List.of(
                loreValue("Price", money(price)),
                loreValue("Seller", Component.text(seller, CUSTOM)),
                loreValue("Expires in", Component.text(TimeFormat.format(timeLeft), CUSTOM)),
                Component.empty(),
                own ? Component.text("This is your listing.", NamedTextColor.GRAY) : loreAction("Click to buy.")
        );
    }

    public static Component auctionPreviousName() {
        return Component.text("Previous Page", CUSTOM, TextDecoration.BOLD);
    }

    public static Component auctionNextName() {
        return Component.text("Next Page", CUSTOM, TextDecoration.BOLD);
    }

    public static Component auctionSortName() {
        return Component.text("Sort", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> auctionSortLore(AuctionSort current) {
        List<Component> lore = new ArrayList<>();
        for (AuctionSort sort : AuctionSort.values()) {
            lore.add(sort == current
                    ? Component.text("» " + sort.displayName(), CUSTOM)
                    : Component.text("  " + sort.displayName(), NamedTextColor.GRAY));
        }
        lore.add(Component.empty());
        lore.add(loreAction("Click to change."));
        return lore;
    }

    public static Component auctionFilterName() {
        return Component.text("Filter", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> auctionFilterLore(AuctionCategory current) {
        List<Component> lore = new ArrayList<>();
        for (AuctionCategory category : AuctionCategory.values()) {
            lore.add(category == current
                    ? Component.text("» " + category.displayName(), CUSTOM)
                    : Component.text("  " + category.displayName(), NamedTextColor.GRAY));
        }
        lore.add(Component.empty());
        lore.add(loreAction("Left-click for next, right-click for previous."));
        return lore;
    }

    public static Component auctionInfoName() {
        return Component.text("Auction House", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> auctionInfoLore(double balance, int listings) {
        return List.of(
                loreValue("Your balance", money(balance)),
                loreValue("Listings", Component.text(listings, CUSTOM)),
                Component.empty(),
                Component.text("Sell the item in your hand with", NamedTextColor.WHITE),
                Component.text("/ah sell <price>", CUSTOM),
                Component.empty(),
                loreAction("Click to refresh.")
        );
    }

    public static Component auctionSearchName() {
        return Component.text("Search", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> auctionSearchLore(String search) {
        return List.of(
                loreValue("Current", search.isEmpty()
                        ? Component.text("None", NamedTextColor.GRAY)
                        : Component.text(search, CUSTOM)),
                Component.empty(),
                loreAction("Left-click to search."),
                loreAction("Right-click to clear.")
        );
    }

    public static Component auctionYourItemsName() {
        return Component.text("Your Items", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> auctionYourItemsLore(int active, int expired, int max) {
        return List.of(
                loreValue("Active", Component.text(active + "/" + max, CUSTOM)),
                loreValue("Expired", Component.text(expired, CUSTOM)),
                Component.empty(),
                loreAction("Click to manage your listings.")
        );
    }

    public static Component auctionEmptyName() {
        return Component.text("No listings found", NamedTextColor.RED, TextDecoration.BOLD);
    }

    public static List<Component> auctionEmptyLore() {
        return List.of(Component.text("Try a different search or filter.", NamedTextColor.WHITE));
    }

    // =============================================================
    // Auction: search
    // =============================================================

    /** Dialog title for the search box. */
    public static final Component AUCTION_SEARCH_TITLE = Component.text("Search Auctions");

    /** Label above the search box. */
    public static final Component AUCTION_SEARCH_LABEL = Component.text("Item name", NamedTextColor.WHITE);

    // =============================================================
    // Text input dialogs
    // =============================================================

    public static final Component TEXT_INPUT_CONFIRM = Component.text("Confirm", NamedTextColor.GREEN);
    public static final Component TEXT_INPUT_CANCEL = Component.text("Cancel", NamedTextColor.RED);

    // =============================================================
    // Confirm menus (pay, listing, buying)
    // =============================================================

    public static final Component CONFIRM_MENU_CONFIRM = Component.text("Confirm", NamedTextColor.GREEN, TextDecoration.BOLD);
    public static final Component CONFIRM_MENU_CANCEL = Component.text("Cancel", NamedTextColor.RED, TextDecoration.BOLD);

    public static final List<Component> CONFIRM_MENU_CANCEL_LORE = List.of(
            Component.empty(),
            Component.text("Click to cancel.", NamedTextColor.WHITE)
    );

    // Buying
    public static Component auctionConfirmTitle() {
        return Component.text("CONFIRM PURCHASE", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> auctionConfirmLore(double price) {
        return List.of(
                Component.empty(),
                Component.text("Click to buy this item.", NamedTextColor.WHITE),
                loreValue("Cost", money(price))
        );
    }

    public static List<Component> auctionCancelLore() {
        return List.of(
                Component.empty(),
                Component.text("Click to return to the auction house.", NamedTextColor.WHITE)
        );
    }

    // Listing (/ah sell)
    public static Component auctionListConfirmTitle() {
        return Component.text("CONFIRM LISTING", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> auctionListPreviewLore(double price) {
        return List.of(
                loreValue("Price", money(price)),
                loreValue("Lasts", Component.text(Settings.AUCTION_LISTING_DURATION_HOURS / 24 + " days", CUSTOM))
        );
    }

    public static List<Component> auctionListConfirmLore(double price) {
        return List.of(
                Component.empty(),
                Component.text("Click to list this item.", NamedTextColor.WHITE),
                loreValue("Price", money(price))
        );
    }

    public static final Component AUCTION_ITEM_CHANGED = AUCTION_PREFIX
            .append(Component.text("The item in your hand changed, so the listing was cancelled.", NamedTextColor.RED));

    public static final Component AUCTION_LIST_CANCELLED = AUCTION_PREFIX
            .append(Component.text("Listing cancelled.", NamedTextColor.WHITE));

    // Paying (/pay)
    public static Component payConfirmTitle() {
        return Component.text("CONFIRM PAYMENT", CUSTOM, TextDecoration.BOLD);
    }

    public static Component payPreviewName(String target) {
        return Component.text(target, CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> payPreviewLore(double amount) {
        return List.of(loreValue("Amount", money(amount)));
    }

    public static List<Component> payConfirmLore(String target, double amount) {
        return List.of(
                Component.empty(),
                Component.text("Click to pay " + target + ".", NamedTextColor.WHITE),
                loreValue("Amount", money(amount))
        );
    }

    public static final Component PAY_CANCELLED = PAY_PREFIX
            .append(Component.text("Payment cancelled.", NamedTextColor.WHITE));

    // =============================================================
    // Auction: your items menu
    // =============================================================

    public static Component auctionYourItemsTitle() {
        return Component.text("YOUR LISTINGS", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> auctionActiveLore(double price, long timeLeft) {
        return List.of(
                loreValue("Price", money(price)),
                loreValue("Expires in", Component.text(TimeFormat.format(timeLeft), CUSTOM)),
                loreValue("Status", Component.text("Active", NamedTextColor.GREEN)),
                Component.empty(),
                loreAction("Click to cancel and take it back.")
        );
    }

    public static List<Component> auctionExpiredLore(double price) {
        return List.of(
                loreValue("Price", money(price)),
                loreValue("Status", Component.text("Expired", NamedTextColor.RED)),
                Component.empty(),
                loreAction("Click to reclaim.")
        );
    }

    public static Component auctionFreeSlotName() {
        return Component.text("Empty Slot", NamedTextColor.GRAY, TextDecoration.BOLD);
    }

    public static List<Component> auctionFreeSlotLore(int limit) {
        return List.of(
                Component.text("You can list another item here.", NamedTextColor.WHITE),
                loreValue("Your limit", Component.text(limit + " listings", CUSTOM)),
                Component.empty(),
                loreAction("Hold an item and use /ah sell <price>.")
        );
    }

    public static Component auctionLockedSlotName() {
        return Component.text("Locked Slot", NamedTextColor.RED, TextDecoration.BOLD);
    }

    public static List<Component> auctionLockedSlotLore(int limit) {
        return List.of(
                Component.text("You have reached your listing limit.", NamedTextColor.WHITE),
                loreValue("Your limit", Component.text(limit + " listings", CUSTOM)),
                Component.empty(),
                loreAction("Rank up to list more items. See /ranks.")
        );
    }

    public static Component auctionBackName() {
        return Component.text("Back", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> auctionBackLore() {
        return List.of(Component.text("Return to the auction house.", NamedTextColor.WHITE));
    }

    // =============================================================
    // Auction: results
    // =============================================================

    public static final Component AUCTION_GONE = AUCTION_PREFIX
            .append(Component.text("That listing is no longer available.", NamedTextColor.RED));

    public static final Component AUCTION_OWN = AUCTION_PREFIX
            .append(Component.text("You cannot buy your own listing.", NamedTextColor.RED));

    public static final Component AUCTION_PAYMENT_FAILED = AUCTION_PREFIX
            .append(Component.text("The payment could not be processed. No money was taken.", NamedTextColor.RED));

    public static Component auctionNotEnoughMoney(double balance, double price) {
        return AUCTION_PREFIX
                .append(Component.text("You do not have enough money.\n", NamedTextColor.RED))
                .append(Component.text("Balance: ", NamedTextColor.WHITE))
                .append(money(balance))
                .append(Component.text(" | Cost: ", NamedTextColor.WHITE))
                .append(money(price));
    }

    public static Component auctionPurchased(ItemStack item, double price, String seller) {
        return AUCTION_PREFIX
                .append(Component.text("You bought ", NamedTextColor.WHITE))
                .append(itemName(item))
                .append(Component.text(" from ", NamedTextColor.WHITE))
                .append(Component.text(seller, CUSTOM))
                .append(Component.text(" for ", NamedTextColor.WHITE))
                .append(money(price))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component auctionSold(ItemStack item, double price, String buyer) {
        return AUCTION_PREFIX
                .append(Component.text(buyer, CUSTOM))
                .append(Component.text(" bought your ", NamedTextColor.WHITE))
                .append(itemName(item))
                .append(Component.text(" for ", NamedTextColor.WHITE))
                .append(money(price))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component auctionOfflineSales(int count, double total) {
        return AUCTION_PREFIX
                .append(Component.text("While you were away, you sold ", NamedTextColor.WHITE))
                .append(Component.text(count + " listing" + (count == 1 ? "" : "s"), CUSTOM))
                .append(Component.text(" for ", NamedTextColor.WHITE))
                .append(money(total))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component auctionCancelled(ItemStack item) {
        return AUCTION_PREFIX
                .append(Component.text("Cancelled your listing of ", NamedTextColor.WHITE))
                .append(itemName(item))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component auctionReclaimed(ItemStack item) {
        return AUCTION_PREFIX
                .append(Component.text("Reclaimed ", NamedTextColor.WHITE))
                .append(itemName(item))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component auctionExpired(ItemStack item) {
        return AUCTION_PREFIX
                .append(Component.text("Your listing of ", NamedTextColor.WHITE))
                .append(itemName(item))
                .append(Component.text(" expired. Reclaim it from ", NamedTextColor.WHITE))
                .append(Component.text("/ah", CUSTOM).clickEvent(ClickEvent.runCommand("/ah")))
                .append(Component.text(" » Your Items.", NamedTextColor.WHITE));
    }

    public static Component auctionExpiredReminder(int count) {
        return AUCTION_PREFIX
                .append(Component.text("You have ", NamedTextColor.WHITE))
                .append(Component.text(count + " expired listing" + (count == 1 ? "" : "s"), CUSTOM))
                .append(Component.text(" to reclaim in ", NamedTextColor.WHITE))
                .append(Component.text("/ah", CUSTOM).clickEvent(ClickEvent.runCommand("/ah")))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    // =============================================================
    // Withdraw: money notes
    // =============================================================

    public static final Material MONEY_NOTE_MATERIAL = Material.PAPER;

    public static Component moneyNoteName() {
        return Component.text("Money Note", CUSTOM, TextDecoration.BOLD);
    }

    /** withdrawnBy is null for notes made with /banknote give (no "Withdrawn by" line). */
    public static List<Component> moneyNoteLore(double amount, String withdrawnBy) {
        if (withdrawnBy == null) {
            return List.of(
                    loreValue("Amount", money(amount)),
                    Component.empty(),
                    loreAction("Right-click to redeem.")
            );
        }
        return List.of(
                loreValue("Amount", money(amount)),
                loreValue("Withdrawn by", Component.text(withdrawnBy, CUSTOM)),
                Component.empty(),
                loreAction("Right-click to redeem.")
        );
    }

    // /banknote give
    public static final Component BANKNOTE_USAGE = WITHDRAW_PREFIX
            .append(Component.text("Usage: ", NamedTextColor.RED))
            .append(Component.text("/banknote give <amount> [player]", CUSTOM));

    public static final Component BANKNOTE_PLAYER_NOT_FOUND = WITHDRAW_PREFIX
            .append(Component.text("That player could not be found.", NamedTextColor.RED));

    public static Component banknoteGiven(double amount, String player) {
        return WITHDRAW_PREFIX
                .append(Component.text("Gave ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(" a money note worth ", NamedTextColor.WHITE))
                .append(money(amount))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static final Component WITHDRAW_USAGE = WITHDRAW_PREFIX
            .append(Component.text("Usage: ", NamedTextColor.RED))
            .append(Component.text("/withdraw <amount>", CUSTOM));

    public static final Component WITHDRAW_INVALID_AMOUNT = WITHDRAW_PREFIX
            .append(Component.text("That is not a valid amount.", NamedTextColor.RED));

    public static final Component WITHDRAW_INVENTORY_FULL = WITHDRAW_PREFIX
            .append(Component.text("Your inventory is full, so the withdrawal was cancelled.", NamedTextColor.RED));

    public static final Component WITHDRAW_FAILED = WITHDRAW_PREFIX
            .append(Component.text("The withdrawal could not be processed. No money was taken.", NamedTextColor.RED));

    public static Component withdrawTooLow(double min) {
        return WITHDRAW_PREFIX
                .append(Component.text("The minimum withdrawal is ", NamedTextColor.RED))
                .append(money(min))
                .append(Component.text(".", NamedTextColor.RED));
    }

    public static Component withdrawNotEnough(double balance, double amount) {
        return WITHDRAW_PREFIX
                .append(Component.text("You do not have enough money to withdraw that amount.\n", NamedTextColor.RED))
                .append(Component.text("Balance: ", NamedTextColor.WHITE))
                .append(money(balance))
                .append(Component.text(" | Requested: ", NamedTextColor.WHITE))
                .append(money(amount));
    }

    public static Component withdrawSuccess(double amount) {
        return WITHDRAW_PREFIX
                .append(Component.text("Withdrew ", NamedTextColor.WHITE))
                .append(money(amount))
                .append(Component.text(" into a money note.", NamedTextColor.WHITE));
    }

    public static Component moneyNoteRedeemed(double amount) {
        return WITHDRAW_PREFIX
                .append(Component.text("You redeemed a money note worth ", NamedTextColor.WHITE))
                .append(money(amount))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static final Component MONEY_NOTE_ALREADY_USED = WITHDRAW_PREFIX
            .append(Component.text("This money note has already been used.", NamedTextColor.RED));

    public static final Component MONEY_NOTE_ERROR = WITHDRAW_PREFIX
            .append(Component.text("This money note could not be redeemed. No money was added.", NamedTextColor.RED));

    public static final Component MONEY_NOTE_NO_CRAFT = WITHDRAW_PREFIX
            .append(Component.text("Money notes cannot be used for crafting.", NamedTextColor.RED));

    // =============================================================
    // Pay
    // =============================================================

    public static final Component PAY_USAGE = PAY_PREFIX
            .append(Component.text("Usage: ", NamedTextColor.RED))
            .append(Component.text("/pay <player> <amount>", CUSTOM));

    public static final Component PAY_PLAYER_NOT_FOUND = PAY_PREFIX
            .append(Component.text("That player could not be found.", NamedTextColor.RED));

    public static final Component PAY_SELF = PAY_PREFIX
            .append(Component.text("You cannot pay yourself.", NamedTextColor.RED));

    public static final Component PAY_INVALID_AMOUNT = PAY_PREFIX
            .append(Component.text("That is not a valid amount.", NamedTextColor.RED));

    public static final Component PAY_FAILED = PAY_PREFIX
            .append(Component.text("The payment could not be processed. No money was taken.", NamedTextColor.RED));

    public static Component payNotEnough(double balance, double amount) {
        return PAY_PREFIX
                .append(Component.text("You do not have enough money to make that payment.\n", NamedTextColor.RED))
                .append(Component.text("Balance: ", NamedTextColor.WHITE))
                .append(money(balance))
                .append(Component.text(" | Requested: ", NamedTextColor.WHITE))
                .append(money(amount));
    }

    public static Component paySent(String target, double amount) {
        return PAY_PREFIX
                .append(Component.text("You sent ", NamedTextColor.WHITE))
                .append(money(amount))
                .append(Component.text(" to ", NamedTextColor.WHITE))
                .append(Component.text(target, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component payReceived(String sender, double amount) {
        return PAY_PREFIX
                .append(Component.text("You received ", NamedTextColor.WHITE))
                .append(money(amount))
                .append(Component.text(" from ", NamedTextColor.WHITE))
                .append(Component.text(sender, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    // =============================================================
    // Shop (/shop and /sell)
    // Menu items, lore and navigation bars are in config.yml
    // =============================================================

    public static final Component SHOP_PREFIX = prefix("SHOP");

    // Menu titles (section titles come from /sections/)
    public static final Component SHOP_MAIN_TITLE = Component.text("Shop", CUSTOM, TextDecoration.BOLD);

    public static final Component SELL_MENU_TITLE = Component.text("Sell", CUSTOM, TextDecoration.BOLD);

    /** The /sell menu's sell button (last slot): the live total of what's in the menu. */
    public static ItemStack sellButton(String price) {
        return MenuItems.item(Material.LIME_STAINED_GLASS_PANE, Component.text(price, NamedTextColor.GREEN), List.of());
    }

    /** The menu that opens when a shop item is clicked. */
    public static Component shopItemMenuTitle(Component item) {
        return Component.text()
                .append(Component.text("Shop", CUSTOM))
                .append(Component.text(" > ", NamedTextColor.DARK_GRAY, TextDecoration.BOLD))
                .append(item.colorIfAbsent(NamedTextColor.DARK_GRAY))
                .build();
    }

    // Buy inventory confirm menu
    public static Component shopBuyInventoryConfirmTitle() {
        return Component.text("CONFIRM PURCHASE", CUSTOM, TextDecoration.BOLD);
    }

    public static List<Component> shopBuyInventoryConfirmLore(int amount, String price) {
        return List.of(
                Component.empty(),
                Component.text("Click to buy " + amount + " of this item.", NamedTextColor.WHITE),
                loreValue("Cost", Component.text(price, CUSTOM))
        );
    }

    public static List<Component> shopBuyInventoryCancelLore() {
        return List.of(
                Component.empty(),
                Component.text("Click to go back.", NamedTextColor.WHITE)
        );
    }

    // Commands
    public static final Component SHOP_USAGE = SHOP_PREFIX
            .append(Component.text("Usage: ", NamedTextColor.RED))
            .append(Component.text("/shop [section] [player]", CUSTOM));

    public static final Component SHOP_SECTION_NOT_FOUND = SHOP_PREFIX
            .append(Component.text("Can not find a shop section called by that name.", NamedTextColor.RED));

    public static final Component SHOP_PLAYER_NOT_FOUND = SHOP_PREFIX
            .append(Component.text("That player does not exist or is not online.", NamedTextColor.RED));

    public static Component shopOpenedFor(String player, String section) {
        return SHOP_PREFIX
                .append(Component.text("Opened ", NamedTextColor.WHITE))
                .append(Component.text(section, CUSTOM))
                .append(Component.text(" for ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static final Component SHOP_RELOAD_USAGE = SHOP_PREFIX
            .append(Component.text("Usage: ", NamedTextColor.RED))
            .append(Component.text("/cybereconomy reload", CUSTOM));

    public static Component shopReloaded(int sections) {
        return SHOP_PREFIX
                .append(Component.text("All configs reloaded. ", NamedTextColor.WHITE))
                .append(Component.text(sections, CUSTOM))
                .append(Component.text(" shop sections loaded.", NamedTextColor.WHITE));
    }

    public static final Component SHOP_RELOAD_FAILED = SHOP_PREFIX
            .append(Component.text("An error has occurred while reloading, look inside the console for the error.", NamedTextColor.RED));

    public static Component shopBannedGameMode(String gameMode) {
        return SHOP_PREFIX
                .append(Component.text("You cannot buy/sell items while being in " + gameMode + ".", NamedTextColor.RED));
    }

    // Opening sections
    public static final Component SHOP_NO_SECTION_PERMISSION = SHOP_PREFIX
            .append(Component.text("You do not have the required permission to open this shop section.", NamedTextColor.RED));

    public static final Component SHOP_SECTION_EMPTY = SHOP_PREFIX
            .append(Component.text("This shop section has no items yet.", NamedTextColor.RED));

    // Buying / selling
    public static Component shopBought(int amount, Component item, String price) {
        return SHOP_PREFIX
                .append(Component.text("You bought ", NamedTextColor.WHITE))
                .append(Component.text(amount + " ", NamedTextColor.WHITE))
                .append(item.colorIfAbsent(CUSTOM))
                .append(Component.text(" for ", NamedTextColor.WHITE))
                .append(Component.text(price, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    /** Chat message after selling (item menu and /sell). The price has no $ (it's added here). */
    public static Component shopSold(String price) {
        return Component.text("$ ", NamedTextColor.GREEN)
                .append(Component.text(price, NamedTextColor.WHITE));
    }

    // Action bar after buying / selling (transaction-messages: ACTION_BAR or BOTH)
    public static Component shopBoughtActionBar(String price) {
        return Component.text("$ ", NamedTextColor.RED)
                .append(Component.text(price, NamedTextColor.WHITE));
    }

    public static Component shopSoldActionBar(String price) {
        return Component.text("$ ", NamedTextColor.GREEN)
                .append(Component.text(price, NamedTextColor.WHITE));
    }


    // /worth
    public static final Component WORTH_USAGE = SHOP_PREFIX
            .append(Component.text("Hold an item or use ", NamedTextColor.RED))
            .append(Component.text("/worth <item>", CUSTOM))
            .append(Component.text(".", NamedTextColor.RED));

    public static Component worthUnknownItem(String item) {
        return SHOP_PREFIX
                .append(Component.text("Unknown item: ", NamedTextColor.RED))
                .append(Component.text(item, CUSTOM));
    }

    public static Component worthNotInShop(Component item) {
        return SHOP_PREFIX
                .append(item.colorIfAbsent(CUSTOM))
                .append(Component.text(" is not in the shop. ", NamedTextColor.WHITE))
                .append(Component.text("Unsellable", NamedTextColor.RED, TextDecoration.BOLD));
    }

    /**
     * "Diamond: Buy $100 each | Sell $25 each (64 for $1,600)".
     * A null price means it can't be bought / sold.
     */
    public static Component worth(Component item, String buyEach, String sellEach, int stack, String sellStack) {
        Component sell = sellEach == null
                ? Component.text("Unsellable", NamedTextColor.RED, TextDecoration.BOLD)
                : Component.text()
                        .append(Component.text(sellEach, CUSTOM))
                        .append(Component.text(" each (" + stack + " for ", NamedTextColor.WHITE))
                        .append(Component.text(sellStack, CUSTOM))
                        .append(Component.text(")", NamedTextColor.WHITE))
                        .build();
        Component buy = buyEach == null
                ? Component.text("Cannot be bought", NamedTextColor.RED)
                : Component.text(buyEach, CUSTOM).append(Component.text(" each", NamedTextColor.WHITE));

        return SHOP_PREFIX
                .append(item.colorIfAbsent(CUSTOM).decorationIfAbsent(TextDecoration.BOLD, TextDecoration.State.TRUE))
                .append(Component.text("\n  Sell: ", NamedTextColor.WHITE))
                .append(sell)
                .append(Component.text("\n  Buy: ", NamedTextColor.WHITE))
                .append(buy);
    }

    public static final Component SHOP_CANNOT_BUY = SHOP_PREFIX
            .append(Component.text("This item cannot be purchased.", NamedTextColor.RED));

    public static final Component SHOP_CANNOT_SELL = SHOP_PREFIX
            .append(Component.text("This item cannot be sold.", NamedTextColor.RED));

    public static Component shopNotEnoughItems(int amount) {
        return SHOP_PREFIX
                .append(Component.text("You do not have " + amount + " of this item inside your inventory.", NamedTextColor.RED));
    }

    public static final Component SHOP_NONE_TO_SELL = SHOP_PREFIX
            .append(Component.text("You do not have any of this item inside your inventory.", NamedTextColor.RED));

    public static Component shopNotEnoughMoney(String currency) {
        return SHOP_PREFIX
                .append(Component.text("You do not have enough " + currency + ".", NamedTextColor.RED));
    }

    public static final Component SHOP_MORE_SPACE_NEEDED = SHOP_PREFIX
            .append(Component.text("Please make more space inside your inventory and then try again.", NamedTextColor.RED));

    public static Component shopCouldNotStore(int amount) {
        return SHOP_PREFIX
                .append(Component.text(amount + " item(s) couldn't be added to your inventory because it is full.", NamedTextColor.RED));
    }

    public static final Component SHOP_DROPPING_REMAINING = SHOP_PREFIX
            .append(Component.text("You do not have enough space in your inventory, dropping the remaining items on the ground.", NamedTextColor.RED));

    public static final Component SHOP_TRANSACTION_FAILED = SHOP_PREFIX
            .append(Component.text("The transaction could not be processed. Nothing was taken.", NamedTextColor.RED));

    // /sell
    public static final Component SELL_NOTHING_SOLD = SHOP_PREFIX
            .append(Component.text("No items found which can be sold.", NamedTextColor.RED));
}
