package me.sbpro.cybermastery.reward;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Coins for mastery levels, paid automatically:
 * every level gives 1 coin, every 5th level 3 coins and every 10th level 10 coins (instead of, not on top).
 *
 * CyberCoins is optional: when it isn't running nothing is paid (and nothing is marked paid,
 * so the coins are paid once it is back).
 */
public final class CoinRewards {

    private CoinRewards() {
    }

    /** Coins for reaching one level. */
    public static int coinsFor(int level) {
        if (level % 10 == 0) {
            return 10;
        }
        if (level % 5 == 0) {
            return 3;
        }
        return 1;
    }

    /** Coins for reaching every level from {@code fromExclusive + 1} to {@code toInclusive}. */
    public static long coinsBetween(int fromExclusive, int toInclusive) {
        long total = 0;
        for (int level = fromExclusive + 1; level <= toInclusive; level++) {
            total += coinsFor(level);
        }
        return total;
    }

    public static boolean available() {
        Plugin coins = Bukkit.getPluginManager().getPlugin("CyberCoins");
        return coins != null && coins.isEnabled();
    }

    /** Gives the coins. Only call when {@link #available()} is true. */
    public static void give(Player player, long amount) {
        if (amount > 0) {
            CoinsBridge.give(player.getUniqueId(), amount);
        }
    }
}
