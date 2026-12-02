package me.sbpro.cyberstaff.anticheat;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.UUID;

/**
 * Everything /flags and /sus need about one player without loading every flag:
 * how many times each check flagged them, and when the last flag was.
 *
 * @param counts check -> flag count, most flags first
 */
public record FlagSummary(
        UUID uuid,
        String name,
        LinkedHashMap<CheckType, Integer> counts,
        Instant lastFlag
) {

    public int total() {
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }
}
