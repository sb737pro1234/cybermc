package me.sbpro.cyberstaff.report;

import java.time.Instant;
import java.util.UUID;

/** One player reporting another player for one reason. */
public record Report(
        long reportId,
        UUID targetUuid,
        String targetName,
        String reason,
        UUID reporterUuid,
        String reporterName,
        Instant createdAt
) {
}
