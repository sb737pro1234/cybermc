package me.sbpro.cyberstaff.rollback;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Backup files: plugins/CyberStaff/backups/&lt;type folder&gt;/&lt;uuid&gt;/&lt;timestamp&gt;.yml,
 * the same layout and keys as InventoryRollbackPlus.
 *
 * All file work runs on one background thread, in order, so a save is always on disk before a later read.
 */
public final class BackupStorage {

    /** A player with backups: how many in total and the newest one's time. */
    public record Summary(int count, long latest) {
    }

    private final JavaPlugin plugin;
    private final RollbackConfig config;
    private final File root;
    private final ExecutorService io = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "CyberStaff-Rollback");
        thread.setDaemon(true);
        return thread;
    });

    public BackupStorage(JavaPlugin plugin, RollbackConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.root = new File(plugin.getDataFolder(), "backups");
    }

    /** Lets queued saves finish (up to 10 seconds) before the plugin stops. */
    public void shutdown() {
        io.shutdown();
        try {
            if (!io.awaitTermination(10, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Some inventory backups were still saving when the server stopped.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    // ================================================================
    //                             WRITE
    // ================================================================

    /** Writes the backup, then deletes the oldest ones over that type's max-saves. */
    public CompletableFuture<Void> save(Backup backup) {
        int max = config.maxSaves(backup.type());
        return CompletableFuture.runAsync(() -> {
            File folder = folder(backup.type(), backup.uuid());
            if (!folder.isDirectory() && !folder.mkdirs()) {
                plugin.getLogger().warning("Could not create " + folder.getPath());
                return;
            }

            YamlConfiguration yaml = new YamlConfiguration();
            yaml.set("inventory", backup.inventory());
            yaml.set("armour", backup.armour());
            yaml.set("enderchest", backup.enderChest());
            yaml.set("xp", backup.xp());
            yaml.set("health", backup.health());
            yaml.set("hunger", backup.hunger());
            yaml.set("saturation", backup.saturation());
            yaml.set("location.world", backup.world());
            yaml.set("location.x", backup.x());
            yaml.set("location.y", backup.y());
            yaml.set("location.z", backup.z());
            yaml.set("logType", backup.type().name());
            yaml.set("version", "CyberStaff");
            yaml.set("deathReason", backup.deathReason());
            try {
                yaml.save(new File(folder, backup.timestamp() + ".yml"));
            } catch (IOException exception) {
                plugin.getLogger().log(Level.WARNING, "Could not save inventory backup for " + backup.uuid(), exception);
                return;
            }

            List<Long> times = timestampsNow(backup.type(), backup.uuid());
            for (int i = max; i < times.size(); i++) {
                File old = new File(folder, times.get(i) + ".yml");
                if (!old.delete()) {
                    plugin.getLogger().warning("Could not delete old backup " + old.getPath());
                }
            }
        }, io);
    }

    // ================================================================
    //                             READ
    // ================================================================

    /** Backup times of this type, newest first. */
    public CompletableFuture<List<Long>> timestamps(UUID uuid, LogType type) {
        return CompletableFuture.supplyAsync(() -> timestampsNow(type, uuid), io);
    }

    /** How many backups of each type the player has. */
    public CompletableFuture<Map<LogType, Integer>> counts(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            Map<LogType, Integer> counts = new EnumMap<>(LogType.class);
            for (LogType type : LogType.values()) {
                counts.put(type, timestampsNow(type, uuid).size());
            }
            return counts;
        }, io);
    }

    /** These backups (items still encoded). Missing or broken files are left out. */
    public CompletableFuture<List<Backup>> load(UUID uuid, LogType type, List<Long> timestamps) {
        return CompletableFuture.supplyAsync(() -> {
            List<Backup> backups = new ArrayList<>();
            for (long timestamp : timestamps) {
                Backup backup = read(uuid, type, timestamp);
                if (backup != null) {
                    backups.add(backup);
                }
            }
            return backups;
        }, io);
    }

    public CompletableFuture<Backup> load(UUID uuid, LogType type, long timestamp) {
        return CompletableFuture.supplyAsync(() -> read(uuid, type, timestamp), io);
    }

    /** Everyone with at least one backup. */
    public CompletableFuture<Map<UUID, Summary>> players() {
        return CompletableFuture.supplyAsync(() -> {
            Map<UUID, Summary> players = new HashMap<>();
            for (LogType type : LogType.values()) {
                File[] folders = new File(root, type.folder()).listFiles(File::isDirectory);
                if (folders == null) {
                    continue;
                }
                for (File folder : folders) {
                    UUID uuid;
                    try {
                        uuid = UUID.fromString(folder.getName());
                    } catch (IllegalArgumentException exception) {
                        continue;
                    }
                    List<Long> times = timestampsNow(type, uuid);
                    if (times.isEmpty()) {
                        continue;
                    }
                    players.merge(uuid, new Summary(times.size(), times.getFirst()),
                            (a, b) -> new Summary(a.count() + b.count(), Math.max(a.latest(), b.latest())));
                }
            }
            return players;
        }, io);
    }

    // ================================================================
    //                            HELPERS
    // ================================================================

    private File folder(LogType type, UUID uuid) {
        return new File(new File(root, type.folder()), uuid.toString());
    }

    private List<Long> timestampsNow(LogType type, UUID uuid) {
        File[] files = folder(type, uuid).listFiles((dir, name) -> name.endsWith(".yml"));
        List<Long> times = new ArrayList<>();
        if (files == null) {
            return times;
        }
        for (File file : files) {
            try {
                times.add(Long.parseLong(file.getName().substring(0, file.getName().length() - 4)));
            } catch (NumberFormatException ignored) {
                // Not a backup file
            }
        }
        times.sort(Comparator.reverseOrder());
        return times;
    }

    private Backup read(UUID uuid, LogType type, long timestamp) {
        File file = new File(folder(type, uuid), timestamp + ".yml");
        if (!file.isFile()) {
            return null;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        String reason = yaml.getString("deathReason");
        return new Backup(
                uuid,
                type,
                timestamp,
                yaml.getString("inventory"),
                yaml.getString("armour"),
                yaml.getString("enderchest"),
                number(yaml.get("xp")),
                number(yaml.get("health")),
                (int) number(yaml.get("hunger")),
                (float) number(yaml.get("saturation")),
                yaml.getString("location.world"),
                number(yaml.get("location.x")),
                number(yaml.get("location.y")),
                number(yaml.get("location.z")),
                reason == null || reason.isBlank() ? null : reason
        );
    }

    /** Numbers may be saved as numbers or text (older InventoryRollbackPlus files). */
    private static double number(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null ? 0 : Double.parseDouble(value.toString());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
