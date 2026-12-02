package me.sbpro.cyberstaff.anticheat;

import java.time.Instant;
import java.util.UUID;

/** One anticheat flag: a check that failed for a player. */
public record Flag(
        long flagId,
        UUID playerUuid,
        String playerName,
        CheckType check,
        String details,
        Instant createdAt
) {
}
