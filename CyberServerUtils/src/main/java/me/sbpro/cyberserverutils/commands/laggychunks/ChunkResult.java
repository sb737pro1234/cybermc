package me.sbpro.cyberserverutils.commands.laggychunks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import me.sbpro.cyberserverutils.clearing.EntityCounts;

/** A loaded chunk with at least entity-threshold entities, and the players whose view distance includes it. */
public record ChunkResult(World world, int x, int z, EntityCounts counts, List<String> renderedBy) {

    /**
     * Every chunk inside any online player's view distance (all worlds) with at least threshold entities,
     * most entities first.
     */
    public static List<ChunkResult> scan(int threshold) {
        List<ChunkResult> results = new ArrayList<>();

        for (World world : Bukkit.getWorlds()) {
            List<Player> players = world.getPlayers();
            if (players.isEmpty()) {
                continue;
            }

            // Chunk -> names of players rendering it
            Map<Long, TreeSet<String>> rendered = new HashMap<>();
            for (Player player : players) {
                int viewDistance = player.getViewDistance();
                Location location = player.getLocation();
                int centerX = location.getBlockX() >> 4;
                int centerZ = location.getBlockZ() >> 4;
                for (int x = centerX - viewDistance; x <= centerX + viewDistance; x++) {
                    for (int z = centerZ - viewDistance; z <= centerZ + viewDistance; z++) {
                        rendered.computeIfAbsent(key(x, z), k -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER)).add(player.getName());
                    }
                }
            }

            // One pass over the world's entities, counted per rendered chunk
            Map<Long, EntityCounts> counts = new HashMap<>();
            for (Entity entity : world.getEntities()) {
                Location location = entity.getLocation();
                long key = key(location.getBlockX() >> 4, location.getBlockZ() >> 4);
                if (rendered.containsKey(key)) {
                    counts.computeIfAbsent(key, k -> new EntityCounts()).add(entity.getType());
                }
            }

            for (Map.Entry<Long, EntityCounts> entry : counts.entrySet()) {
                if (entry.getValue().total() >= threshold) {
                    long key = entry.getKey();
                    results.add(new ChunkResult(world, (int) (key >> 32), (int) key, entry.getValue(),
                            List.copyOf(rendered.get(key))));
                }
            }
        }

        results.sort(Comparator.comparingInt((ChunkResult result) -> result.counts().total()).reversed());
        return results;
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }
}
