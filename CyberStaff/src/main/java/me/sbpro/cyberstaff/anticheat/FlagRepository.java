package me.sbpro.cyberstaff.anticheat;

import me.sbpro.cyberstaff.database.DatabaseManager;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** cyber_flags table: anticheat flags, shared by every server on the network (when using MySQL). */
public final class FlagRepository {

    /** One (player, check) group from {@link #summaries()}. */
    public record SummaryRow(UUID uuid, String name, CheckType check, int count, Instant lastFlag) {
    }

    private final DatabaseManager database;

    private final ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "CyberStaff-FlagDB");
        thread.setDaemon(true);
        return thread;
    });

    public FlagRepository(DatabaseManager database) {
        this.database = database;
    }

    public boolean createTable() {

        String mysql = """
                CREATE TABLE IF NOT EXISTS cyber_flags (
                    flag_id BIGINT NOT NULL AUTO_INCREMENT,
                    player_uuid CHAR(36) NOT NULL,
                    player_name VARCHAR(16) NOT NULL,
                    check_id VARCHAR(32) NOT NULL,
                    details VARCHAR(255) NOT NULL,
                    created_at TIMESTAMP(3) NOT NULL,
                    PRIMARY KEY (flag_id),
                    INDEX idx_flag_player (player_uuid)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
                """;

        String sqlite = """
                CREATE TABLE IF NOT EXISTS cyber_flags (
                    flag_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    player_uuid TEXT NOT NULL,
                    player_name TEXT NOT NULL,
                    check_id TEXT NOT NULL,
                    details TEXT NOT NULL,
                    created_at INTEGER NOT NULL
                )
                """;

        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(database.isSqlite() ? sqlite : mysql)) {

            statement.executeUpdate();

            if (database.isSqlite()) {
                try (PreparedStatement index = connection.prepareStatement(
                        "CREATE INDEX IF NOT EXISTS idx_flag_player ON cyber_flags (player_uuid)")) {
                    index.executeUpdate();
                }
            }
            return true;

        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    public CompletableFuture<Flag> add(UUID uuid, String name, CheckType check, String details) {
        return CompletableFuture.supplyAsync(() -> {

            String sql = database.adapt("""
                    INSERT INTO cyber_flags (player_uuid, player_name, check_id, details, created_at)
                    VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP(3))
                    """);

            try (Connection connection = database.connection();
                 PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setString(1, uuid.toString());
                statement.setString(2, name);
                statement.setString(3, check.id());
                statement.setString(4, truncate(details));
                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    long id = keys.next() ? keys.getLong(1) : -1;
                    return new Flag(id, uuid, name, check, details, Instant.now());
                }

            } catch (SQLException exception) {
                throw new DatabaseException(exception);
            }
        }, executor);
    }

    /** Flag counts per player and check (cheap: one row per player/check pair). */
    public CompletableFuture<List<SummaryRow>> summaries() {
        return CompletableFuture.supplyAsync(() -> {

            String sql = """
                    SELECT player_uuid, MAX(player_name) AS player_name, check_id,
                           COUNT(*) AS flag_count, MAX(created_at) AS last_flag
                    FROM cyber_flags
                    GROUP BY player_uuid, check_id
                    """;

            List<SummaryRow> rows = new ArrayList<>();

            try (Connection connection = database.connection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    CheckType check = CheckType.fromId(resultSet.getString("check_id"));
                    if (check == null) {
                        continue; // check removed in a newer version
                    }
                    rows.add(new SummaryRow(
                            UUID.fromString(resultSet.getString("player_uuid")),
                            resultSet.getString("player_name"),
                            check,
                            resultSet.getInt("flag_count"),
                            instant(resultSet, "last_flag")
                    ));
                }
                return rows;

            } catch (SQLException exception) {
                throw new DatabaseException(exception);
            }
        }, executor);
    }

    /** A player's newest flags, newest first. */
    public CompletableFuture<List<Flag>> recent(UUID uuid, int limit) {
        return CompletableFuture.supplyAsync(() -> {

            String sql = """
                    SELECT flag_id, player_uuid, player_name, check_id, details, created_at
                    FROM cyber_flags
                    WHERE player_uuid = ?
                    ORDER BY flag_id DESC
                    LIMIT ?
                    """;

            List<Flag> flags = new ArrayList<>();

            try (Connection connection = database.connection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, uuid.toString());
                statement.setInt(2, limit);

                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        CheckType check = CheckType.fromId(resultSet.getString("check_id"));
                        if (check == null) {
                            continue;
                        }
                        flags.add(new Flag(
                                resultSet.getLong("flag_id"),
                                UUID.fromString(resultSet.getString("player_uuid")),
                                resultSet.getString("player_name"),
                                check,
                                resultSet.getString("details"),
                                instant(resultSet, "created_at")
                        ));
                    }
                }
                return flags;

            } catch (SQLException exception) {
                throw new DatabaseException(exception);
            }
        }, executor);
    }

    /** Deletes every flag on this player. Returns how many were removed. */
    public CompletableFuture<Integer> deleteByPlayer(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = database.connection();
                 PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM cyber_flags WHERE player_uuid = ?")) {

                statement.setString(1, uuid.toString());
                return statement.executeUpdate();

            } catch (SQLException exception) {
                throw new DatabaseException(exception);
            }
        }, executor);
    }

    /** MySQL gives a TIMESTAMP, SQLite stores epoch milliseconds. */
    private Instant instant(ResultSet resultSet, String column) throws SQLException {
        if (database.isSqlite()) {
            return Instant.ofEpochMilli(resultSet.getLong(column));
        }
        Timestamp timestamp = resultSet.getTimestamp(column);
        return timestamp != null ? timestamp.toInstant() : Instant.EPOCH;
    }

    private static String truncate(String details) {
        return details.length() <= 255 ? details : details.substring(0, 255);
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    public static final class DatabaseException extends RuntimeException {
        public DatabaseException(Throwable cause) {
            super(cause);
        }
    }
}
