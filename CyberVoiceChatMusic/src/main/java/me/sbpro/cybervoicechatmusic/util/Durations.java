package me.sbpro.cybervoicechatmusic.util;

/** Song lengths as m:ss / h:mm:ss. */
public final class Durations {

    private Durations() {}

    /** "3:07", "1:02:45", or "LIVE" for streams / unknown lengths (negative or huge). */
    public static String format(long millis) {
        if (millis < 0 || millis >= Long.MAX_VALUE / 2) {
            return "LIVE";
        }
        long totalSeconds = millis / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return hours > 0
                ? String.format("%d:%02d:%02d", hours, minutes, seconds)
                : String.format("%d:%02d", minutes, seconds);
    }

    /** Parses "90", "1:30" or "1:02:30" to milliseconds; -1 if invalid. */
    public static long parse(String input) {
        String[] parts = input.trim().split(":");
        if (parts.length > 3) return -1;
        long seconds = 0;
        try {
            for (String part : parts) {
                long value = Long.parseLong(part);
                if (value < 0) return -1;
                seconds = seconds * 60 + value;
            }
        } catch (NumberFormatException e) {
            return -1;
        }
        return seconds * 1000;
    }
}
