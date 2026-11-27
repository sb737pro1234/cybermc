package me.sbpro.cyberstaff.report;

import me.sbpro.cyberstaff.CyberStaff;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Caches every report (refreshed every 10s so reports from other servers show up)
 * and enforces the cooldown: the same player can report the same person for the
 * same reason once every 10 minutes.
 */
public final class ReportManager {

    public static final Duration COOLDOWN = Duration.ofMinutes(10);

    private final CyberStaff plugin;
    private final ReportRepository repository;

    /** Target -> their reports, oldest first. */
    private final Map<UUID, List<Report>> cache = new ConcurrentHashMap<>();

    private BukkitTask refreshTask;

    public ReportManager(CyberStaff plugin, ReportRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
    }

    public void start() {
        refreshAll();
        refreshTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::refreshAll, 20L * 10, 20L * 10);
    }

    public void shutdown() {
        if (refreshTask != null) {
            refreshTask.cancel();
        }
    }

    public CompletableFuture<Void> refreshAll() {
        return repository.findAll().thenAccept(reports -> {
            Map<UUID, List<Report>> grouped = new HashMap<>();
            for (Report report : reports) {
                grouped.computeIfAbsent(report.targetUuid(), ignored -> new ArrayList<>()).add(report);
            }
            cache.clear();
            grouped.forEach((uuid, list) -> cache.put(uuid, List.copyOf(list)));
        });
    }

    /** All reports against this player, oldest first. */
    public List<Report> reportsFor(UUID target) {
        return cache.getOrDefault(target, List.of());
    }

    /** Every reported player, with their latest name. */
    public Map<UUID, String> reportedPlayers() {
        Map<UUID, String> players = new HashMap<>();
        cache.forEach((uuid, reports) -> {
            if (!reports.isEmpty()) {
                players.put(uuid, reports.get(reports.size() - 1).targetName());
            }
        });
        return players;
    }

    /** Reason -> how many times this player was reported for it, most reported first. */
    public LinkedHashMap<String, Integer> countsFor(UUID target) {
        Map<String, Integer> counts = new HashMap<>();
        Map<String, String> displayNames = new HashMap<>();

        for (Report report : reportsFor(target)) {
            String key = normalise(report.reason());
            counts.merge(key, 1, Integer::sum);
            displayNames.putIfAbsent(key, report.reason());
        }

        LinkedHashMap<String, Integer> sorted = new LinkedHashMap<>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .forEach(entry -> sorted.put(displayNames.get(entry.getKey()), entry.getValue()));
        return sorted;
    }

    /** Time left before this reporter can report this target for this reason again, or Duration.ZERO. */
    public Duration cooldownLeft(UUID reporter, UUID target, String reason) {
        String normalised = normalise(reason);
        Instant now = Instant.now();

        return reportsFor(target).stream()
                .filter(report -> report.reporterUuid().equals(reporter))
                .filter(report -> normalise(report.reason()).equals(normalised))
                .map(report -> Duration.between(now, report.createdAt().plus(COOLDOWN)))
                .filter(left -> !left.isNegative() && !left.isZero())
                .max(Comparator.naturalOrder())
                .orElse(Duration.ZERO);
    }

    public CompletableFuture<Report> add(UUID target, String targetName, String reason,
                                         UUID reporter, String reporterName) {
        return repository.add(target, targetName, reason, reporter, reporterName)
                .thenApply(report -> {
                    // Add straight to the cache so the cooldown applies immediately.
                    List<Report> updated = new ArrayList<>(reportsFor(target));
                    updated.add(report);
                    cache.put(target, List.copyOf(updated));
                    return report;
                });
    }

    /** Removes every report against this player (they drop off /reports, and off /sus if they have no notes). */
    public CompletableFuture<Integer> clear(UUID target) {
        return repository.deleteByTarget(target).thenApply(removed -> {
            cache.remove(target);
            return removed;
        });
    }

    private static String normalise(String input) {
        return input.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }
}
