package me.sbpro.cyberstaff.sus;

import java.time.Instant;
import java.util.UUID;

/**
 * One SUS reason added by one staff member.
 *
 * @param confidence how sure the staff member is, 1 (not very) to 5 (certain)
 */
public record SusNote(
        long susId,
        UUID playerUuid,
        String playerName,
        String reason,
        int confidence,
        UUID staffUuid,
        String staffName,
        Instant createdAt
) {

    public static final int MIN_CONFIDENCE = 1;
    public static final int MAX_CONFIDENCE = 5;

    public static int clampConfidence(int confidence) {
        return Math.max(MIN_CONFIDENCE, Math.min(MAX_CONFIDENCE, confidence));
    }
}
