package me.sbpro.cybereconomy.shop;

import java.util.Map;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import me.sbpro.cybermastery.CyberMastery;

/** The only class that touches CyberMastery, so CyberEconomy still loads without it. */
final class MasteryBridge {

    private MasteryBridge() {}

    static double percent(Plugin plugin, Player player, Material material) {
        return ((CyberMastery) plugin).sellBonusPercent(player, material);
    }

    static String category(Plugin plugin, Material material) {
        return ((CyberMastery) plugin).sellBonusCategory(material);
    }

    static Map<String, String> multipliers(Plugin plugin, Player player) {
        return ((CyberMastery) plugin).sellMultipliers(player);
    }
}
