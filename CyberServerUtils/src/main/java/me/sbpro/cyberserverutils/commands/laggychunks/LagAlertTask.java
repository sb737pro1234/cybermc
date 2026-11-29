package me.sbpro.cyberserverutils.commands.laggychunks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;
import me.sbpro.cyberserverutils.clearing.EntityCounts;

/**
 * Every check-seconds, counts entities per loaded chunk in every world and alerts staff
 * (cyber.laggychunks.alerts) about chunks at or over the alert threshold. Each chunk has a cooldown.
 */
public final class LagAlertTask {

    public static final String PERMISSION = "cyber.laggychunks.alerts";
    private static final int MAX_ALERTS_PER_CHECK = 5;

    private record ChunkAlert(World world, int x, int z, EntityCounts counts) {}

    private final CyberServerUtils plugin;
    private final Map<String, Long> lastAlerted = new HashMap<>();

    private BukkitTask task;
    private int threshold;
    private long cooldownMillis;

    public LagAlertTask(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        FileConfiguration config = plugin.getConfig();
        if (!plugin.chunkFinderEnabled() || !config.getBoolean("chunk-finder.alerts.enabled", true)) {
            return;
        }
        threshold = Math.max(1, config.getInt("chunk-finder.alerts.threshold", 100));
        cooldownMillis = Math.max(0, config.getInt("chunk-finder.alerts.cooldown-minutes", 10)) * 60_000L;
        long period = Math.max(10, config.getInt("chunk-finder.alerts.check-seconds", 60)) * 20L;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::check, period, period);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        lastAlerted.clear();
    }

    private void check() {
        List<Player> staff = Bukkit.getOnlinePlayers().stream()
                .filter(player -> player.hasPermission(PERMISSION))
                .map(player -> (Player) player)
                .toList();
        if (staff.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        lastAlerted.values().removeIf(time -> now - time >= cooldownMillis);

        List<ChunkAlert> alerts = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            Map<Long, EntityCounts> chunks = new HashMap<>();
            for (Entity entity : world.getEntities()) {
                Location location = entity.getLocation();
                long key = ((long) (location.getBlockX() >> 4) << 32) | ((location.getBlockZ() >> 4) & 0xFFFFFFFFL);
                chunks.computeIfAbsent(key, k -> new EntityCounts()).add(entity.getType());
            }
            for (Map.Entry<Long, EntityCounts> entry : chunks.entrySet()) {
                if (entry.getValue().total() < threshold) {
                    continue;
                }
                String id = world.getName() + ":" + entry.getKey();
                if (lastAlerted.containsKey(id)) {
                    continue;
                }
                lastAlerted.put(id, now);
                alerts.add(new ChunkAlert(world, (int) (entry.getKey() >> 32), (int) (long) entry.getKey(), entry.getValue()));
            }
        }
        if (alerts.isEmpty()) {
            return;
        }

        alerts.sort(Comparator.comparingInt((ChunkAlert alert) -> alert.counts().total()).reversed());
        List<Component> messages = new ArrayList<>();
        for (int i = 0; i < Math.min(MAX_ALERTS_PER_CHECK, alerts.size()); i++) {
            ChunkAlert alert = alerts.get(i);
            messages.add(Messages.lagAlert(alert.world(), alert.x(), alert.z(), alert.counts()));
        }
        if (alerts.size() > MAX_ALERTS_PER_CHECK) {
            messages.add(Messages.moreLagAlerts(alerts.size() - MAX_ALERTS_PER_CHECK));
        }
        for (Player player : staff) {
            messages.forEach(player::sendMessage);
        }
    }
}
