package me.sbpro.cybermastery.bonus;

import me.sbpro.cybermastery.model.Category;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Settings from sell-bonus.yml: which items each category boosts, and how much each milestone is worth.
 *
 * A category has {@link #MILESTONES} milestones, one per 10% of its levels; the last one is Category Master.
 */
public final class SellBonus {

    public static final int MILESTONES = 10;

    /** One player's bonus in one category. */
    public record Status(long levels, long maxLevels, int milestones, double percent) {

        public boolean master() {
            return milestones >= MILESTONES;
        }

        /** Levels still needed for the next milestone (0 when master). */
        public long levelsToNext() {
            if (master()) {
                return 0;
            }
            // Smallest level count that reaches milestones + 1: ceil(maxLevels * (m + 1) / 10)
            long target = (maxLevels * (milestones + 1) + MILESTONES - 1) / MILESTONES;
            return Math.max(0, target - levels);
        }
    }

    private final double perMilestone;
    private final Map<Material, Category> items;
    private final Map<Category, String> descriptions;

    private SellBonus(double perMilestone, Map<Material, Category> items, Map<Category, String> descriptions) {
        this.perMilestone = perMilestone;
        this.items = items;
        this.descriptions = descriptions;
    }

    public static SellBonus load(ConfigurationSection root, Logger logger) {
        double perMilestone = Math.max(0, root.getDouble("per-milestone", 7.5));
        Map<Material, Category> items = new EnumMap<>(Material.class);
        Map<Category, String> descriptions = new EnumMap<>(Category.class);

        ConfigurationSection section = root.getConfigurationSection("items");
        List<Map.Entry<Category, String>> wildcards = new ArrayList<>();

        if (section != null) {
            // Pass 1: exact names
            for (String key : section.getKeys(false)) {
                Category category = Category.fromKey(key);
                if (category == null) {
                    logger.warning("Unknown category '" + key + "' in sell-bonus.yml.");
                    continue;
                }

                descriptions.put(category, section.getString(key + ".description", ""));

                for (String raw : section.getStringList(key + ".match")) {
                    String pattern = raw.trim().toUpperCase(Locale.ROOT);
                    if (pattern.contains("*")) {
                        wildcards.add(Map.entry(category, pattern));
                        continue;
                    }

                    Material material = Material.matchMaterial(pattern);
                    if (material == null || !material.isItem()) {
                        logger.warning("Unknown item '" + pattern + "' in sell-bonus.yml (" + key + ").");
                        continue;
                    }
                    put(items, material, category, logger);
                }
            }

            // Pass 2: wildcards (never override exact names)
            for (Map.Entry<Category, String> wildcard : wildcards) {
                Pattern regex = Pattern.compile("^" + Pattern.quote(wildcard.getValue()).replace("*", "\\E.*\\Q") + "$");
                for (Material material : Material.values()) {
                    if (material.isLegacy() || !material.isItem() || items.containsKey(material)) {
                        continue;
                    }
                    if (regex.matcher(material.name()).matches()) {
                        items.put(material, wildcard.getKey());
                    }
                }
            }
        }

        return new SellBonus(perMilestone, items, descriptions);
    }

    private static void put(Map<Material, Category> items, Material material, Category category, Logger logger) {
        Category existing = items.putIfAbsent(material, category);
        if (existing != null && existing != category) {
            logger.warning(material + " is listed under both " + existing.key() + " and " + category.key()
                    + " in sell-bonus.yml; using " + existing.key() + ".");
        }
    }

    /** The category that boosts this item, or null. */
    public Category category(Material material) {
        return material == null ? null : items.get(material);
    }

    public String description(Category category) {
        return descriptions.getOrDefault(category, "");
    }

    public double perMilestone() {
        return perMilestone;
    }

    public double maxPercent() {
        return perMilestone * MILESTONES;
    }

    /** Milestones reached with these levels (0..10). */
    public static int milestones(long levels, long maxLevels) {
        if (maxLevels <= 0 || levels <= 0) {
            return 0;
        }
        return (int) Math.min(MILESTONES, levels * MILESTONES / maxLevels);
    }

    public Status status(long levels, long maxLevels) {
        int milestones = milestones(levels, maxLevels);
        return new Status(levels, maxLevels, milestones, milestones * perMilestone);
    }

    /** 1.075 -> "1.075x", 1.3 -> "1.3x", 1 -> "1x". */
    public static String multiplier(double percent) {
        BigDecimal value = BigDecimal.valueOf(1 + percent / 100D).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros();
        return value.toPlainString() + "x";
    }

    /** 7.5 -> "7.5", 15 -> "15". */
    public static String percent(double percent) {
        return BigDecimal.valueOf(percent).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
