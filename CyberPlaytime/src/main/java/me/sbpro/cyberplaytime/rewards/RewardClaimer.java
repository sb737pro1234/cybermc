package me.sbpro.cyberplaytime.rewards;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;

import me.sbpro.cyberplaytime.Messages;
import me.sbpro.cyberplaytime.Rewards;

/** Works out each milestone's state for a player and handles claiming. */
public final class RewardClaimer {

    public enum State { LOCKED, CLAIMABLE, CLAIMED }

    private final ClaimManager claims;

    public RewardClaimer(ClaimManager claims) {
        this.claims = claims;
    }

    /** Total time played, in ticks. Despite its name, PLAY_ONE_MINUTE tracks total ticks played. */
    public static long playtimeTicks(OfflinePlayer player) {
        return player.getStatistic(Statistic.PLAY_ONE_MINUTE);
    }

    public State state(Player player, Milestone milestone) {
        if (claims.hasClaimed(player.getUniqueId(), milestone)) return State.CLAIMED;
        return playtimeTicks(player) >= milestone.requiredTicks() ? State.CLAIMABLE : State.LOCKED;
    }

    /** Milestones the player has reached but not claimed yet. */
    public List<Milestone> claimable(Player player) {
        return Rewards.MILESTONES.stream()
                .filter(milestone -> state(player, milestone) == State.CLAIMABLE)
                .toList();
    }

    public void claim(Player player, Milestone milestone) {
        switch (state(player, milestone)) {
            case CLAIMED -> {
                player.sendMessage(Messages.ALREADY_CLAIMED);
                player.playSound(Messages.SOUND_ERROR);
            }
            case LOCKED -> {
                player.sendMessage(Messages.milestoneLocked(milestone, milestone.requiredTicks() - playtimeTicks(player)));
                player.playSound(Messages.SOUND_ERROR);
            }
            case CLAIMABLE -> {
                // Saved before the rewards are given, so a crash mid-claim can't let it be claimed twice
                claims.markClaimed(player.getUniqueId(), milestone);

                for (String command : milestone.commands()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", player.getName()));
                }

                player.sendMessage(Messages.milestoneClaimed(milestone));
                player.playSound(Messages.SOUND_CLAIM);
            }
        }
    }
}
