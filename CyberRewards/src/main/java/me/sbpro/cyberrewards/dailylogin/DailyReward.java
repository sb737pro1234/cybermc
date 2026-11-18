package me.sbpro.cyberrewards.dailylogin;

import java.util.List;

/**
 * One day of the daily login calendar, from rewards.yml.
 *
 * @param displayName raw Display Name (& codes / &#hex), or null if not set
 * @param commands    console commands run on claim (%player% is replaced)
 */
public record DailyReward(int day, String displayName, List<String> commands) {
}
