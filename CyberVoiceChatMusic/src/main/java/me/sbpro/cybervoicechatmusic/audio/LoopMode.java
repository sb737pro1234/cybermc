package me.sbpro.cybervoicechatmusic.audio;

import java.util.Locale;

/** What happens when a song ends. */
public enum LoopMode {
    OFF("Off"),
    TRACK("Song"),
    QUEUE("Queue");

    private final String displayName;

    LoopMode(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public LoopMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** off / track / song / queue / all, or null. */
    public static LoopMode parse(String input) {
        return switch (input.toLowerCase(Locale.ROOT)) {
            case "off", "none", "false" -> OFF;
            case "track", "song", "one" -> TRACK;
            case "queue", "all" -> QUEUE;
            default -> null;
        };
    }
}
