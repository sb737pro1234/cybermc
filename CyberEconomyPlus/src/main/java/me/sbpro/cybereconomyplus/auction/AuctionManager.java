package me.sbpro.cybereconomyplus.auction;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.milkbowl.vault.economy.Economy;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomyplus.CyberEconomyPlus;
import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.Settings;
import me.sbpro.cybereconomyplus.util.MenuItems;

/**
 * Auction house listings, cached in memory and stored in auctions.db (SQLite). Every change is written to the
 * database before items or money move, so a failed write can't duplicate anything. Buying pays the seller
 * straight away through Vault; sellers who were offline get a summary when they next join.
 */
public final class AuctionManager {

    private final CyberEconomyPlus plugin;
    private final AuctionDatabase database;

    private final Map<UUID, AuctionListing> listings = new LinkedHashMap<>();
    private final Map<UUID, AuctionSession> sessions = new HashMap<>();

    public AuctionManager(CyberEconomyPlus plugin, AuctionDatabase database) {
        this.plugin = plugin;
        this.database = database;
        database.loadListings().forEach(listing -> listings.put(listing.id(), listing));
    }

    public void start() {
        long scanTicks = Settings.AUCTION_EXPIRED_SCAN_SECONDS * 20L;
        Bukkit.getScheduler().runTaskTimer(plugin, this::expireListings, scanTicks, scanTicks);

        // Keep open menus up to date (timers, sold listings)
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof AuctionMenu menu) {
                    menu.render();
                }
            }
        }, 20L, 20L);
    }

    public void close() {
        database.close();
    }

    public CyberEconomyPlus plugin() {
        return plugin;
    }

    public AuctionSession session(Player player) {
        return sessions.computeIfAbsent(player.getUniqueId(), id -> new AuctionSession());
    }

    public AuctionListing listing(UUID id) {
        return listings.get(id);
    }

    // =============================================================
    // Queries
    // =============================================================

    /** Active listings matching the session's filter and search, in its sort order. */
    public List<AuctionListing> browse(AuctionSession session) {
        long now = System.currentTimeMillis();
        String search = session.search.toLowerCase(Locale.ROOT);

        return listings.values().stream()
                .filter(listing -> listing.isActive(now))
                .filter(listing -> session.category.matches(listing.item()))
                .filter(listing -> search.isEmpty() || searchText(listing.item()).contains(search))
                .sorted(session.sort.comparator())
                .toList();
    }

    /** The seller's active and expired listings, newest first. */
    public List<AuctionListing> playerListings(UUID seller) {
        return listings.values().stream()
                .filter(listing -> listing.seller().equals(seller))
                .sorted(Comparator.comparingLong(AuctionListing::listedAt).reversed())
                .toList();
    }

    public int activeCount(UUID seller) {
        long now = System.currentTimeMillis();
        return (int) listings.values().stream()
                .filter(listing -> listing.seller().equals(seller) && listing.isActive(now))
                .count();
    }

    /** How many active listings the player may have (cyber.auction.listings.<n>, default 9). */
    public static int listingLimit(Player player) {
        for (int limit : Settings.AUCTION_LISTING_LIMITS) {
            if (player.hasPermission("cyber.auction.listings." + limit)) return limit;
        }
        return Settings.AUCTION_DEFAULT_LISTINGS;
    }

    public int activeCount() {
        long now = System.currentTimeMillis();
        return (int) listings.values().stream().filter(listing -> listing.isActive(now)).count();
    }

    /** Material names of active listings, for /ah <item> tab completion. */
    public List<String> listedMaterialNames() {
        long now = System.currentTimeMillis();
        return listings.values().stream()
                .filter(listing -> listing.isActive(now))
                .map(listing -> listing.item().getType().name().toLowerCase(Locale.ROOT))
                .distinct()
                .sorted()
                .toList();
    }

    /** Lower-case material name (with spaces and underscores) plus any custom name. */
    private static String searchText(ItemStack item) {
        String material = item.getType().name().toLowerCase(Locale.ROOT);
        StringBuilder text = new StringBuilder(material).append(' ').append(material.replace('_', ' '));

        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            text.append(' ').append(PlainTextComponentSerializer.plainText()
                    .serialize(item.getItemMeta().displayName()).toLowerCase(Locale.ROOT));
        }
        return text.toString();
    }

    // =============================================================
    // Actions
    // =============================================================

    /** /ah sell <price>: lists a copy of the item. Returns false if it couldn't be saved (keep the item). */
    public boolean create(Player seller, ItemStack item, double price) {
        long now = System.currentTimeMillis();
        long duration = Settings.AUCTION_LISTING_DURATION_HOURS * 3_600_000L;

        AuctionListing listing = new AuctionListing(UUID.randomUUID(), seller.getUniqueId(), seller.getName(),
                item.clone(), price, now, now + duration, false);
        if (!database.insert(listing)) return false;

        listings.put(listing.id(), listing);
        return true;
    }

    /** Buys a listing. Returns true if it went through (messages are sent either way). */
    public boolean buy(Player buyer, UUID id) {
        AuctionListing listing = listings.get(id);
        if (listing == null || !listing.isActive(System.currentTimeMillis())) {
            fail(buyer, Messages.AUCTION_GONE);
            return false;
        }
        if (listing.seller().equals(buyer.getUniqueId())) {
            fail(buyer, Messages.AUCTION_OWN);
            return false;
        }

        Economy economy = plugin.economy();
        double price = listing.price();
        if (!economy.has(buyer, price)) {
            fail(buyer, Messages.auctionNotEnoughMoney(economy.getBalance(buyer), price));
            return false;
        }

        // Take it off the auction house first, then move the money (put it back if the payment fails)
        if (!database.delete(id)) {
            fail(buyer, Messages.AUCTION_PAYMENT_FAILED);
            return false;
        }
        listings.remove(id);

        OfflinePlayer seller = Bukkit.getOfflinePlayer(listing.seller());
        boolean paid = economy.withdrawPlayer(buyer, price).transactionSuccess();
        if (paid && !economy.depositPlayer(seller, price).transactionSuccess()) {
            economy.depositPlayer(buyer, price);
            paid = false;
        }
        if (!paid) {
            if (database.insert(listing)) listings.put(id, listing);
            fail(buyer, Messages.AUCTION_PAYMENT_FAILED);
            return false;
        }

        Player onlineSeller = seller.getPlayer();
        if (onlineSeller != null) {
            onlineSeller.sendMessage(Messages.auctionSold(listing.item(), price, buyer.getName()));
            onlineSeller.playSound(Messages.SOUND_MONEY);
        } else {
            database.addOfflineSale(listing.seller(), price);
        }

        MenuItems.giveOrDrop(buyer, listing.item().clone());
        buyer.sendMessage(Messages.auctionPurchased(listing.item(), price, listing.sellerName()));
        buyer.playSound(Messages.SOUND_SUCCESS);
        return true;
    }

    /** Your Items click: cancels an active listing or reclaims an expired one. */
    public void takeBack(Player seller, UUID id) {
        AuctionListing listing = listings.get(id);
        if (listing == null || !listing.seller().equals(seller.getUniqueId()) || !database.delete(id)) {
            fail(seller, Messages.AUCTION_GONE);
            return;
        }

        boolean active = listing.isActive(System.currentTimeMillis());
        listings.remove(id);

        MenuItems.giveOrDrop(seller, listing.item().clone());
        seller.sendMessage(active ? Messages.auctionCancelled(listing.item()) : Messages.auctionReclaimed(listing.item()));
        seller.playSound(Messages.SOUND_CLICK);
    }

    private void expireListings() {
        long now = System.currentTimeMillis();

        for (AuctionListing listing : List.copyOf(listings.values())) {
            if (listing.expired() || now < listing.expiresAt()) continue;

            database.markExpired(listing.id());
            listings.put(listing.id(), listing.asExpired());

            Player seller = Bukkit.getPlayer(listing.seller());
            if (seller != null) seller.sendMessage(Messages.auctionExpired(listing.item()));
        }
    }

    /** On join: tell the player about offline sales and expired listings waiting to be reclaimed. */
    public void join(Player player) {
        double[] sales = database.loadOfflineSales().get(player.getUniqueId());
        if (sales != null) {
            database.clearOfflineSales(player.getUniqueId());
            player.sendMessage(Messages.auctionOfflineSales((int) sales[0], sales[1]));
        }

        long now = System.currentTimeMillis();
        long expired = listings.values().stream()
                .filter(listing -> listing.seller().equals(player.getUniqueId()) && !listing.isActive(now))
                .count();
        if (expired > 0) player.sendMessage(Messages.auctionExpiredReminder((int) expired));
    }

    public void quit(Player player) {
        sessions.remove(player.getUniqueId());
    }

    private static void fail(Player player, Component message) {
        player.sendMessage(message);
        player.playSound(Messages.SOUND_ERROR);
    }
}
