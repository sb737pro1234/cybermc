package me.sbpro.cyberrewards.dailylogin;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import me.sbpro.cyberrewards.Messages;

/** Works out each calendar day's state for a player and handles claiming. */
public final class DailyLoginClaimer {

    public enum State { CLAIMED, MISSED, CLAIMABLE, LOCKED }

    private final DailyLoginManager login;
    private final DailyRewardManager rewards;

    public DailyLoginClaimer(DailyLoginManager login, DailyRewardManager rewards) {
        this.login = login;
        this.rewards = rewards;
    }

    public State state(Player player, int day) {
        if (login.hasClaimed(player.getUniqueId(), day)) return State.CLAIMED;
        if (day < login.currentDay()) return State.MISSED;
        if (day == login.currentDay()) return State.CLAIMABLE;
        return State.LOCKED;
    }

    public boolean canClaimToday(Player player) {
        return rewards.dayCount() > 0 && state(player, login.currentDay()) == State.CLAIMABLE;
    }

    public void claim(Player player, int day) {
        switch (state(player, day)) {
            case CLAIMED -> {
                player.sendMessage(Messages.ALREADY_CLAIMED);
                player.playSound(Messages.SOUND_ERROR);
            }
            case MISSED -> {
                player.sendMessage(Messages.DAY_MISSED);
                player.playSound(Messages.SOUND_ERROR);
            }
            case LOCKED -> {
                player.sendMessage(Messages.dayLocked(day - login.currentDay()));
                player.playSound(Messages.SOUND_ERROR);
            }
            case CLAIMABLE -> {
                DailyReward reward = rewards.get(day);

                // Saved before the rewards are given, so a crash mid-claim can't let it be claimed twice
                login.markClaimedToday(player.getUniqueId());

                for (String command : reward.commands()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", player.getName()));
                }

                player.sendMessage(Messages.dayClaimed(day, reward.displayName()));
                player.playSound(Messages.SOUND_CLAIM);
            }
        }
    }
}
