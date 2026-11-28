package me.sbpro.cyberserverutils.clearing;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.bukkit.entity.EntityType;

/** Entity count per type, for the breakdowns in /clearlag now, /laggychunks and lag alerts. */
public final class EntityCounts {

    private final Map<EntityType, Integer> counts = new EnumMap<>(EntityType.class);
    private int total;

    public void add(EntityType type) {
        counts.merge(type, 1, Integer::sum);
        total++;
    }

    public int total() {
        return total;
    }

    /** The most common types first. */
    public List<Map.Entry<EntityType, Integer>> top(int limit) {
        return counts.entrySet().stream()
                .sorted(Map.Entry.<EntityType, Integer>comparingByValue(Comparator.reverseOrder()))
                .limit(limit)
                .toList();
    }

    public int typeCount() {
        return counts.size();
    }
}
