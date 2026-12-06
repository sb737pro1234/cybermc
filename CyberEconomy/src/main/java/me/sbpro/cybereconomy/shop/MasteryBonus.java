package me.sbpro.cybereconomy.shop;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The CyberMastery sell bonus: each mastery category boosts the sell price of its own items
 * (Farming -> crops, Foraging -> wood, ...), up to 1.75x. CyberMastery is optional; without it there's no bonus.
 */
public final class MasteryBonus {

    private MasteryBonus() {}

    private static Plugin mastery() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("CyberMastery");
        return plugin != null && plugin.isEnabled() ? plugin : null;
    }

    /** Bonus in % (0 = none). */
    public static double percent(Player player, Material material) {
        Plugin plugin = mastery();
        return plugin == null ? 0 : MasteryBridge.percent(plugin, player, material);
    }

    /** The category that boosts this item ("Farming"), or null. */
    public static String category(Material material) {
        Plugin plugin = mastery();
        return plugin == null ? null : MasteryBridge.category(plugin, material);
    }

    /** 15 -> "1.15x", 7.5 -> "1.075x". */
    public static String multiplierText(double percent) {
        return BigDecimal.valueOf(1 + percent / 100D).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "x";
    }
}
