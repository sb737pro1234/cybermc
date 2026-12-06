package me.sbpro.cybermastery.reward;

import me.sbpro.cybercoins.CyberCoins;
import org.bukkit.Bukkit;

import java.util.UUID;

/**
 * The only class that touches CyberCoins, so CyberMastery still loads without it.
 * Only used after {@link CoinRewards#available()} returned true.
 */
final class CoinsBridge {

    private CoinsBridge() {
    }

    static void give(UUID uuid, long amount) {
        CyberCoins coins = (CyberCoins) Bukkit.getPluginManager().getPlugin("CyberCoins");
        if (coins != null) {
            coins.getCoinManager().addCoins(uuid, amount);
        }
    }
}
