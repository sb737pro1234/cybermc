package me.sbpro.cyberplaytime;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import me.sbpro.cyberplaytime.rewards.Milestone;

/**
 * Playtime milestone definitions: id, name, playtime needed, menu slot, reward lore and the console commands run on claim.
 * Changing a milestone's id makes it claimable again for everyone (claims are stored by id in claimed.yml).
 */
public final class Rewards {

    private Rewards() {}

    /** Size of the rewards menu (multiple of 9). */
    public static final int MENU_SIZE = 54;

    /** Slot of the "Your Playtime" head in the rewards menu. */
    public static final int INFO_SLOT = 49;

    /** How often (in ticks) online players are checked for newly unlocked milestones, and open menus are refreshed. */
    public static final long CHECK_INTERVAL = 20L * 20L;

    public static final List<Milestone> MILESTONES = List.of(
            new Milestone("1h", "1 Hour", Duration.ofHours(1), 10,
                    List.of("$2,500", "2 Coins"),
                    List.of("eco give %player% 2500", "coins give %player% 2")),
            new Milestone("3h", "3 Hours", Duration.ofHours(3), 11,
                    List.of("$5,000", "4 Coins"),
                    List.of("eco give %player% 5000", "coins give %player% 4")),
            new Milestone("6h", "6 Hours", Duration.ofHours(6), 12,
                    List.of("$10,000", "6 Coins"),
                    List.of("eco give %player% 10000", "coins give %player% 6")),
            new Milestone("12h", "12 Hours", Duration.ofHours(12), 13,
                    List.of("$15,000", "8 Coins"),
                    List.of("eco give %player% 15000", "coins give %player% 8")),
            new Milestone("1d", "1 Day", Duration.ofDays(1), 14,
                    List.of("$25,000", "12 Coins"),
                    List.of("eco give %player% 25000", "coins give %player% 12")),
            new Milestone("2d", "2 Days", Duration.ofDays(2), 15,
                    List.of("$50,000", "20 Coins"),
                    List.of("eco give %player% 50000", "coins give %player% 20")),
            new Milestone("3d", "3 Days", Duration.ofDays(3), 16,
                    List.of("$75,000", "30 Coins"),
                    List.of("eco give %player% 75000", "coins give %player% 30")),
            new Milestone("7d", "7 Days", Duration.ofDays(7), 21,
                    List.of("$150,000", "50 Coins"),
                    List.of("eco give %player% 150000", "coins give %player% 50")),
            new Milestone("14d", "14 Days", Duration.ofDays(14), 22,
                    List.of("$300,000", "100 Coins"),
                    List.of("eco give %player% 300000", "coins give %player% 100")),
            new Milestone("30d", "30 Days", Duration.ofDays(30), 23,
                    List.of("$750,000", "250 Coins"),
                    List.of("eco give %player% 750000", "coins give %player% 250"))
    );

    /** Milestone by id (case-insensitive), or null. */
    public static Milestone byId(String id) {
        if (id == null) return null;
        String lower = id.toLowerCase(Locale.ROOT);
        for (Milestone milestone : MILESTONES) {
            if (milestone.id().equals(lower)) return milestone;
        }
        return null;
    }

    /** Milestone shown in the given menu slot, or null. */
    public static Milestone bySlot(int slot) {
        for (Milestone milestone : MILESTONES) {
            if (milestone.slot() == slot) return milestone;
        }
        return null;
    }
}
