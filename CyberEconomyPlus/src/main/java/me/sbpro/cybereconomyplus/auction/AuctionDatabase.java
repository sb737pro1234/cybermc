package me.sbpro.cybereconomyplus.auction;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import me.sbpro.cybereconomyplus.Settings;
import me.sbpro.cybereconomyplus.util.ItemSerializer;

/**
 * SQLite storage for the auction house (plugins/CyberEconomyPlus/auctions.db).
 * Listings are cached in memory by AuctionManager; every change is written here straight away.
 */
public final class AuctionDatabase {

    private final Plugin plugin;
    private Connection connection;

    public AuctionDatabase(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Opens the database and creates the tables. Returns false if it couldn't be opened. */
    public boolean open() {
        File file = new File(plugin.getDataFolder(), Settings.AUCTION_DATABASE_FILE);
        try {
            plugin.getDataFolder().mkdirs();
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());

            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA journal_mode=WAL");
                statement.execute("PRAGMA synchronous=NORMAL");
                statement.execute("""
                        CREATE TABLE IF NOT EXISTS auctions (
                            id TEXT PRIMARY KEY,
                            seller TEXT NOT NULL,
                            seller_name TEXT NOT NULL,
                            item TEXT NOT NULL,
                            price REAL NOT NULL,
                            listed_at INTEGER NOT NULL,
                            expires_at INTEGER NOT NULL,
                            expired INTEGER NOT NULL DEFAULT 0
                        )""");
                statement.execute("""
                        CREATE TABLE IF NOT EXISTS offline_sales (
                            seller TEXT PRIMARY KEY,
                            count INTEGER NOT NULL,
                            total REAL NOT NULL
                        )""");
            }
            return true;
        } catch (ClassNotFoundException | SQLException exception) {
            plugin.getLogger().severe("Could not open " + file.getName() + ": " + exception.getMessage());
            return false;
        }
    }

    public void close() {
        if (connection == null) return;
        try {
            connection.close();
        } catch (SQLException exception) {
            plugin.getLogger().warning("Could not close the auction database: " + exception.getMessage());
        }
    }

    // =============================================================
    // Listings
    // =============================================================

    public List<AuctionListing> loadListings() {
        List<AuctionListing> listings = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM auctions")) {

            while (result.next()) {
                String id = result.getString("id");
                ItemStack item = ItemSerializer.deserialize(result.getString("item"));
                if (item == null) {
                    plugin.getLogger().warning("Skipping auction " + id + ": its item could not be read.");
                    continue;
                }

                try {
                    listings.add(new AuctionListing(
                            UUID.fromString(id),
                            UUID.fromString(result.getString("seller")),
                            result.getString("seller_name"),
                            item,
                            result.getDouble("price"),
                            result.getLong("listed_at"),
                            result.getLong("expires_at"),
                            result.getInt("expired") != 0
                    ));
                } catch (IllegalArgumentException exception) {
                    plugin.getLogger().warning("Skipping auction " + id + ": " + exception.getMessage());
                }
            }
        } catch (SQLException exception) {
            plugin.getLogger().severe("Could not load auctions: " + exception.getMessage());
        }
        return listings;
    }

    public boolean insert(AuctionListing listing) {
        String sql = "INSERT INTO auctions (id, seller, seller_name, item, price, listed_at, expires_at, expired) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, listing.id().toString());
            statement.setString(2, listing.seller().toString());
            statement.setString(3, listing.sellerName());
            statement.setString(4, ItemSerializer.serialize(listing.item()));
            statement.setDouble(5, listing.price());
            statement.setLong(6, listing.listedAt());
            statement.setLong(7, listing.expiresAt());
            statement.setInt(8, listing.expired() ? 1 : 0);
            statement.executeUpdate();
            return true;
        } catch (SQLException exception) {
            plugin.getLogger().severe("Could not save auction " + listing.id() + ": " + exception.getMessage());
            return false;
        }
    }

    /** Returns true if the listing was in the database and is now gone. */
    public boolean delete(UUID id) {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM auctions WHERE id = ?")) {
            statement.setString(1, id.toString());
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            plugin.getLogger().severe("Could not delete auction " + id + ": " + exception.getMessage());
            return false;
        }
    }

    public void markExpired(UUID id) {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE auctions SET expired = 1 WHERE id = ?")) {
            statement.setString(1, id.toString());
            statement.executeUpdate();
        } catch (SQLException exception) {
            plugin.getLogger().warning("Could not expire auction " + id + ": " + exception.getMessage());
        }
    }

    // =============================================================
    // Offline sales
    // =============================================================

    /** Seller -> {count, total}. */
    public Map<UUID, double[]> loadOfflineSales() {
        Map<UUID, double[]> sales = new HashMap<>();
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM offline_sales")) {
            while (result.next()) {
                try {
                    sales.put(UUID.fromString(result.getString("seller")),
                            new double[]{result.getInt("count"), result.getDouble("total")});
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (SQLException exception) {
            plugin.getLogger().severe("Could not load offline sales: " + exception.getMessage());
        }
        return sales;
    }

    public void addOfflineSale(UUID seller, double price) {
        String sql = "INSERT INTO offline_sales (seller, count, total) VALUES (?, 1, ?) "
                + "ON CONFLICT(seller) DO UPDATE SET count = count + 1, total = total + excluded.total";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, seller.toString());
            statement.setDouble(2, price);
            statement.executeUpdate();
        } catch (SQLException exception) {
            plugin.getLogger().warning("Could not save offline sale for " + seller + ": " + exception.getMessage());
        }
    }

    public void clearOfflineSales(UUID seller) {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM offline_sales WHERE seller = ?")) {
            statement.setString(1, seller.toString());
            statement.executeUpdate();
        } catch (SQLException exception) {
            plugin.getLogger().warning("Could not clear offline sales for " + seller + ": " + exception.getMessage());
        }
    }
}
