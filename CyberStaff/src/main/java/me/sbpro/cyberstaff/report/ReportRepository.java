package me.sbpro.cyberstaff.report;

import me.sbpro.cyberstaff.database.DatabaseManager;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** cyber_reports table: player reports, shared by every server on the network (when using MySQL). */
public final class ReportRepository {

    private final DatabaseManager database;

    private final ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "CyberStaff-ReportDB");
        thread.setDaemon(true);
        return thread;
    });

    public ReportRepository(DatabaseManager database) {
        this.database = database;
    }

    public boolean createTable() {

        String mysql = """
                CREATE TABLE IF NOT EXISTS cyber_reports (
                    report_id BIGINT NOT NULL AUTO_INCREMENT,
                    target_uuid CHAR(36) NOT NULL,
                    target_name VARCHAR(16) NOT NULL,
                    reason VARCHAR(255) NOT NULL,
                    reporter_uuid CHAR(36) NOT NULL,
                    reporter_name VARCHAR(16) NOT NULL,
                    created_at TIMESTAMP(3) NOT NULL,
                    PRIMARY KEY (report_id),
                    INDEX idx_report_target (target_uuid)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
                """;

        // SQLite: timestamps stored as epoch milliseconds, like the other tables.
        String sqlite = """
                CREATE TABLE IF NOT EXISTS cyber_reports (
                    report_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    target_uuid TEXT NOT NULL,
                    target_name TEXT NOT NULL,
                    reason TEXT NOT NULL,
                    reporter_uuid TEXT NOT NULL,
                    reporter_name TEXT NOT NULL,
                    created_at INTEGER NOT NULL
                )
                """;

        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(database.isSqlite() ? sqlite : mysql)) {

            statement.executeUpdate();

            if (database.isSqlite()) {
                try (PreparedStatement index = connection.prepareStatement(
                        "CREATE INDEX IF NOT EXISTS idx_report_target ON cyber_reports (target_uuid)")) {
                    index.executeUpdate();
                }
            }
            return true;

        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    public CompletableFuture<List<Report>> findAll() {
        return CompletableFuture.supplyAsync(() -> {

            String sql = """
                    SELECT report_id, target_uuid, target_name, reason,
                           reporter_uuid, reporter_name, created_at
                    FROM cyber_reports
                    ORDER BY report_id ASC
                    """;

            List<Report> reports = new ArrayList<>();

            try (Connection connection = database.connection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    reports.add(map(resultSet));
                }
                return reports;

            } catch (SQLException exception) {
                throw new DatabaseException(exception);
            }
        }, executor);
    }

    public CompletableFuture<Report> add(
            UUID targetUuid,
            String targetName,
            String reason,
            UUID reporterUuid,
            String reporterName
    ) {
        return CompletableFuture.supplyAsync(() -> {

            String sql = database.adapt("""
                    INSERT INTO cyber_reports (
                        target_uuid, target_name, reason,
                        reporter_uuid, reporter_name, created_at
                    )
                    VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP(3))
                    """);

            try (Connection connection = database.connection();
                 PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setString(1, targetUuid.toString());
                statement.setString(2, targetName);
                statement.setString(3, reason);
                statement.setString(4, reporterUuid.toString());
                statement.setString(5, reporterName);
                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Could not retrieve report ID.");
                    }
                    return new Report(keys.getLong(1), targetUuid, targetName, reason,
                            reporterUuid, reporterName, Instant.now());
                }

            } catch (SQLException exception) {
                throw new DatabaseException(exception);
            }
        }, executor);
    }

    /** Deletes every report against this player. Returns how many were removed. */
    public CompletableFuture<Integer> deleteByTarget(UUID targetUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = database.connection();
                 PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM cyber_reports WHERE target_uuid = ?")) {

                statement.setString(1, targetUuid.toString());
                return statement.executeUpdate();

            } catch (SQLException exception) {
                throw new DatabaseException(exception);
            }
        }, executor);
    }

    private Report map(ResultSet resultSet) throws SQLException {
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        return new Report(
                resultSet.getLong("report_id"),
                UUID.fromString(resultSet.getString("target_uuid")),
                resultSet.getString("target_name"),
                resultSet.getString("reason"),
                UUID.fromString(resultSet.getString("reporter_uuid")),
                resultSet.getString("reporter_name"),
                createdAt.toInstant()
        );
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
