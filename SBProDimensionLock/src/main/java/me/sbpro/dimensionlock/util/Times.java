package me.sbpro.dimensionlock.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Unlock times are picked and shown in UK time (follows GMT/BST). */
public final class Times {

    private Times() {}

    public static final ZoneId ZONE = ZoneId.of("Europe/London");

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm", Locale.UK).withZone(ZONE);

    /** "Sat 12 Dec 2026, 18:00" */
    public static String date(Instant instant) {
        return DATE.format(instant);
    }

    /** "2d 4h 13m 5s" (leading zero units dropped). */
    public static String duration(long millis) {
        long total = Math.max(0, (millis + 999) / 1000);
        long days = total / 86400;
        long hours = total % 86400 / 3600;
        long minutes = total % 3600 / 60;
        long seconds = total % 60;

        StringBuilder out = new StringBuilder();
        if (days > 0) out.append(days).append("d ");
        if (days > 0 || hours > 0) out.append(hours).append("h ");
        if (days > 0 || hours > 0 || minutes > 0) out.append(minutes).append("m ");
        out.append(seconds).append('s');
        return out.toString();
    }
}
