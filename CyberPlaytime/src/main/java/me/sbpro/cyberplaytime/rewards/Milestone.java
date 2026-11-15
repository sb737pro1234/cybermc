package me.sbpro.cyberplaytime.rewards;

import java.time.Duration;
import java.util.List;

/**
 * A playtime milestone (see Rewards.java). Each player can claim each milestone once.
 * @param id identifier, used in claimed.yml and /playtime rewards reset
 * @param name display name in the menu and messages
 * @param playtime total playtime needed to unlock it
 * @param slot position in the rewards menu
 * @param rewards what the player gets, as shown in the menu lore (display only)
 * @param commands console commands run on claim; %player% is replaced with the player's name
 */
public record Milestone(String id, String name, Duration playtime, int slot, List<String> rewards, List<String> commands) {

    /** Playtime needed, in ticks (the unit of the PLAY_ONE_MINUTE statistic). */
    public long requiredTicks() {
        return playtime.toMillis() / 50L;
    }
}
