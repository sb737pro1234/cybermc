package me.sbpro.cyberstaff.anticheat;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Records flags (async to the database), sends the "+1 anticheat flag" action bar to staff,
 * and caches a {@link FlagSummary} per player for /flags and /sus (refreshed every 10s so
 * flags from other servers show up).
 */
public final class FlagManager {

    public static final String PERMISSION_VIEW = "cyber.staff.flags";
    public static final String PERMISSION_ALERTS = "cyber.staff.flags.alerts";
    public static final String PERMISSION_CLEAR = "cyber.staff.flags.clear";

    private final CyberStaff plugin;
    private final FlagRepository repository;
    private final AnticheatConfig config;

    private final Map<UUID, FlagSummary> cache = new ConcurrentHashMap<>();

    /** player -> check -> time (ms) of their last recorded flag, for the flag cooldown. */
    private final Map<UUID, EnumMap<CheckType, Long>> lastFlag = new HashMap<>();

    private BukkitTask refreshTask;

    public FlagManager(CyberStaff plugin, FlagRepository repository, AnticheatConfig config) {
        this.plugin = plugin;
        this.repository = repository;
        this.config = config;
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
        return repository.summaries().thenAccept(rows -> {
            Map<UUID, List<FlagRepository.SummaryRow>> grouped = new HashMap<>();
            for (FlagRepository.SummaryRow row : rows) {
                grouped.computeIfAbsent(row.uuid(), ignored -> new ArrayList<>()).add(row);
            }

            Map<UUID, FlagSummary> fresh = new HashMap<>();
            grouped.forEach((uuid, playerRows) -> {
                playerRows.sort(Comparator.comparingInt(FlagRepository.SummaryRow::count).reversed());
                LinkedHashMap<CheckType, Integer> counts = new LinkedHashMap<>();
                Instant last = Instant.EPOCH;
                String name = playerRows.get(0).name();
                for (FlagRepository.SummaryRow row : playerRows) {
                    counts.put(row.check(), row.count());
                    if (row.lastFlag().isAfter(last)) {
                        last = row.lastFlag();
                    }
                }
                fresh.put(uuid, new FlagSummary(uuid, name, counts, last));
            });

            cache.keySet().retainAll(fresh.keySet());
            cache.putAll(fresh);
        }).exceptionally(throwable -> {
            plugin.getLogger().log(Level.WARNING, "Could not refresh anticheat flags", throwable);
            return null;
        });
    }

    // ================================================================
    //                              FLAG
    // ================================================================

    /**
     * Called by the checks (main thread). Ignored while the same check is on cooldown for this player.
     *
     * @param details short explanation for staff, e.g. "0.62 blocks/tick (max 0.36)"
     */
    public void flag(Player player, CheckType check, String details) {
        if (!config.isEnabled(check)) {
            return;
        }

        long now = System.currentTimeMillis();
        EnumMap<CheckType, Long> times = lastFlag.computeIfAbsent(player.getUniqueId(), ignored -> new EnumMap<>(CheckType.class));
        Long last = times.get(check);
        if (last != null && now - last < config.flagCooldownSeconds() * 1000L) {
            return;
        }
        times.put(check, now);

        UUID uuid = player.getUniqueId();
        String name = player.getName();

        // Show it straight away; the database write happens in the background.
        addToCache(uuid, name, check);

        if (config.alerts()) {
            for (Player staff : Bukkit.getOnlinePlayers()) {
                if (staff.hasPermission(PERMISSION_ALERTS)) {
                    staff.sendActionBar(Messages.flagAlert(name, check.displayName()));
                }
            }
        }

        repository.add(uuid, name, check, details).exceptionally(throwable -> {
            plugin.getLogger().log(Level.WARNING, "Could not save anticheat flag for " + name, throwable);
            return null;
        });
    }

    private void addToCache(UUID uuid, String name, CheckType check) {
        FlagSummary old = cache.get(uuid);
        LinkedHashMap<CheckType, Integer> counts = old != null ? new LinkedHashMap<>(old.counts()) : new LinkedHashMap<>();
        counts.merge(check, 1, Integer::sum);

        LinkedHashMap<CheckType, Integer> sorted = new LinkedHashMap<>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<CheckType, Integer>comparingByValue().reversed())
                .forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));

        cache.put(uuid, new FlagSummary(uuid, name, sorted, Instant.now()));
    }

    public void forget(UUID uuid) {
        lastFlag.remove(uuid);
    }

    // ================================================================
    //                              READ
    // ================================================================

    public FlagSummary summary(UUID uuid) {
        return cache.get(uuid);
    }

    /** Check name -> count for /sus (empty if none). */
    public LinkedHashMap<String, Integer> countsFor(UUID uuid) {
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
        FlagSummary summary = cache.get(uuid);
        if (summary != null) {
            summary.counts().forEach((check, count) -> counts.put(check.displayName(), count));
        }
        return counts;
    }

    /** Every flagged player, most flags first. */
    public List<FlagSummary> flaggedPlayers() {
        List<FlagSummary> list = new ArrayList<>(cache.values());
        list.sort(Comparator.comparingInt(FlagSummary::total).reversed()
                .thenComparing(FlagSummary::lastFlag, Comparator.reverseOrder()));
        return list;
    }

    public CompletableFuture<List<Flag>> recent(UUID uuid, int limit) {
        return repository.recent(uuid, limit);
    }

    /** Removes every flag on this player (they drop off /flags, and off /sus if nothing else lists them). */
    public CompletableFuture<Integer> clear(UUID uuid) {
        return repository.deleteByPlayer(uuid).thenApply(removed -> {
            cache.remove(uuid);
            return removed;
        });
    }
}
