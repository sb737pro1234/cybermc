package me.sbpro.cybereconomy.shop;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

    /** The categories CyberMastery has, used when it isn't installed (every multiplier is then 1x). */
    private static final List<String> CATEGORIES = List.of("Blocks", "Slaying", "Farming", "Foraging", "Fishing");

    /**
     * Placeholders for the player's multiplier in every category:
     * %mastery_blocks%, %mastery_slaying%, %mastery_farming%, %mastery_foraging%, %mastery_fishing% -> "1.15x".
     */
    public static Map<String, String> placeholders(Player player) {
        Plugin plugin = mastery();
        Map<String, String> multipliers = new LinkedHashMap<>();
        if (plugin != null) {
            multipliers.putAll(MasteryBridge.multipliers(plugin, player));
        }

        Map<String, String> placeholders = new HashMap<>();
        for (String category : CATEGORIES) {
            placeholders.put(key(category), "1x");
        }
        multipliers.forEach((category, multiplier) -> placeholders.put(key(category), multiplier));
        return placeholders;
    }

    private static String key(String category) {
        return "%mastery_" + category.toLowerCase(Locale.ROOT) + "%";
    }

    /** 15 -> "1.15x", 7.5 -> "1.075x". */
    public static String multiplierText(double percent) {
        return BigDecimal.valueOf(1 + percent / 100D).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "x";
    }
}
