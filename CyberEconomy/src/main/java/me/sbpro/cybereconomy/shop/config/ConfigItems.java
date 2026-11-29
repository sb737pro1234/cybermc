package me.sbpro.cybereconomy.shop.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.MusicInstrument;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.KnowledgeBookMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.MusicInstrumentMeta;
import org.bukkit.inventory.meta.OminousBottleMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;

/** Builds items from config sections (shop items, section items, navigation bar and screen buttons). */
public final class ConfigItems {

    /** Old Bukkit enchantment names used by the default shops. */
    private static final Map<String, String> LEGACY_ENCHANTMENTS = Map.ofEntries(
            Map.entry("arrow_damage", "power"),
            Map.entry("arrow_fire", "flame"),
            Map.entry("arrow_infinite", "infinity"),
            Map.entry("arrow_knockback", "punch"),
            Map.entry("damage_all", "sharpness"),
            Map.entry("damage_arthropods", "bane_of_arthropods"),
            Map.entry("damage_undead", "smite"),
            Map.entry("dig_speed", "efficiency"),
            Map.entry("durability", "unbreaking"),
            Map.entry("loot_bonus_blocks", "fortune"),
            Map.entry("loot_bonus_mobs", "looting"),
            Map.entry("luck", "luck_of_the_sea"),
            Map.entry("oxygen", "respiration"),
            Map.entry("protection_environmental", "protection"),
            Map.entry("protection_explosions", "blast_protection"),
            Map.entry("protection_fall", "feather_falling"),
            Map.entry("protection_fire", "fire_protection"),
            Map.entry("protection_projectile", "projectile_protection"),
            Map.entry("water_worker", "aqua_affinity")
    );

    /** Old material names used by the default shops. */
    private static final Map<String, Material> MATERIAL_ALIASES = Map.of(
            "FIREWORK", Material.FIREWORK_ROCKET,
            "SCUTE", Material.TURTLE_SCUTE,
            "CHAIN", Material.IRON_CHAIN,
            "DISC_FRAGMENT", Material.DISC_FRAGMENT_5,
            "MAGMA", Material.MAGMA_BLOCK
    );

    private ConfigItems() {}

    public static Material material(String raw) {
        if (raw == null || raw.isBlank()) return null;

        String name = raw.trim().toUpperCase(Locale.ROOT);
        Material alias = MATERIAL_ALIASES.get(name);
        if (alias != null) return alias;
        return Material.matchMaterial(name);
    }

    /**
     * The item with everything except its name and lore. Returns null for AIR or a missing material.
     * Problems are logged with {@code where} so the broken entry can be found.
     */
    public static ItemStack base(ConfigurationSection spec, Map<String, String> placeholders, Player viewer,
                                 boolean unsafeEnchants, Logger logger, String where) {
        String materialName = Text.replace(spec.getString("material"), placeholders);
        Material material = material(materialName);
        if (material == null) {
            if (materialName != null && !materialName.equalsIgnoreCase("air")) {
                logger.warning("Unknown material '" + materialName + "' at " + where);
            }
            return null;
        }
        if (material.isAir() || !material.isItem()) return null;

        ItemStack item = new ItemStack(material, Math.max(1, Math.min(99, spec.getInt("stack-size", 1))));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        applyEnchantments(meta, spec.getStringList("enchantments"), unsafeEnchants, logger, where);
        applyPotions(meta, spec.getStringList("potiontypes"), logger, where);
        applySkull(meta, Text.replace(spec.getString("skullowner"), placeholders), viewer);
        applyArmorColor(meta, spec.getString("armorcolor"), logger, where);
        applyInstrument(meta, spec.getString("instrument"), logger, where);
        applyFirework(meta, spec, logger, where);
        applyRecipes(meta, spec.getStringList("recipes"), logger, where);

        if (meta instanceof OminousBottleMeta bottle && spec.contains("ominous-strength")) {
            bottle.setAmplifier(Math.max(0, Math.min(4, spec.getInt("ominous-strength", 1) - 1)));
        }
        if (spec.contains("enchantment-glint")) {
            meta.setEnchantmentGlintOverride(spec.getBoolean("enchantment-glint"));
        }

        item.setItemMeta(meta);
        return item;
    }

    /** A menu item: the base item with its 'name' (or 'displayname') and 'lore'. */
    public static ItemStack menuItem(ConfigurationSection spec, Map<String, String> placeholders, Player viewer,
                                     Logger logger, String where) {
        if (spec == null) return null;

        ItemStack item = base(spec, placeholders, viewer, true, logger, where);
        if (item == null) return null;

        String name = spec.getString("name", spec.getString("displayname"));
        List<String> lore = spec.getStringList("lore");
        item.editMeta(meta -> {
            if (name != null) {
                if (name.isBlank()) {
                    meta.setHideTooltip(true);
                } else {
                    meta.displayName(Text.parse(Text.replace(name, placeholders)));
                }
            }
            if (!lore.isEmpty()) meta.lore(Text.lines(lore, placeholders));
        });
        return item;
    }

    private static void applyEnchantments(ItemMeta meta, List<String> entries, boolean unsafe, Logger logger, String where) {
        for (String entry : entries) {
            String[] parts = entry.split(":");
            String name = parts[0].trim().toLowerCase(Locale.ROOT);
            name = LEGACY_ENCHANTMENTS.getOrDefault(name, name);

            Enchantment enchantment = RegistryAccess.registryAccess()
                    .getRegistry(RegistryKey.ENCHANTMENT)
                    .get(NamespacedKey.minecraft(name));
            if (enchantment == null) {
                logger.warning("Unknown enchantment '" + entry + "' at " + where);
                continue;
            }

            int level = 1;
            if (parts.length > 1) {
                try {
                    level = Integer.parseInt(parts[1].trim());
                } catch (NumberFormatException exception) {
                    logger.warning("Invalid enchantment level '" + entry + "' at " + where);
                }
            }
            if (!unsafe) level = Math.min(level, enchantment.getMaxLevel());

            if (meta instanceof EnchantmentStorageMeta book) {
                book.addStoredEnchant(enchantment, level, true);
            } else {
                meta.addEnchant(enchantment, level, true);
            }
        }
    }

    private static void applyPotions(ItemMeta meta, List<String> entries, Logger logger, String where) {
        if (entries.isEmpty() || !(meta instanceof PotionMeta potion)) return;

        boolean first = true;
        for (String entry : entries) {
            PotionType type = Registry.POTION.get(NamespacedKey.minecraft(entry.trim().toLowerCase(Locale.ROOT)));
            if (type == null) {
                logger.warning("Unknown potion type '" + entry + "' at " + where);
                continue;
            }

            if (first) {
                potion.setBasePotionType(type);
                first = false;
            } else {
                for (PotionEffect effect : type.getPotionEffects()) potion.addCustomEffect(effect, true);
            }
        }
    }

    private static void applySkull(ItemMeta meta, String owner, Player viewer) {
        if (owner == null || owner.isBlank() || !(meta instanceof SkullMeta skull)) return;

        if (viewer != null && viewer.getName().equalsIgnoreCase(owner)) {
            skull.setOwningPlayer(viewer);
        } else {
            skull.setPlayerProfile(Bukkit.createProfile(owner));
        }
    }

    private static void applyArmorColor(ItemMeta meta, String raw, Logger logger, String where) {
        if (raw == null || !(meta instanceof LeatherArmorMeta leather)) return;

        try {
            String hex = raw.replace("#", "").replace("0x", "");
            leather.setColor(Color.fromRGB(Integer.parseInt(hex, 16)));
        } catch (IllegalArgumentException exception) {
            logger.warning("Invalid armorcolor '" + raw + "' at " + where + " (use #RRGGBB)");
        }
    }

    private static void applyInstrument(ItemMeta meta, String raw, Logger logger, String where) {
        if (raw == null || !(meta instanceof MusicInstrumentMeta horn)) return;

        String name = raw.trim().toLowerCase(Locale.ROOT);
        Registry<MusicInstrument> registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.INSTRUMENT);
        MusicInstrument instrument = registry.get(NamespacedKey.minecraft(name));
        if (instrument == null) instrument = registry.get(NamespacedKey.minecraft(name + "_goat_horn"));

        if (instrument == null) {
            logger.warning("Unknown instrument '" + raw + "' at " + where);
            return;
        }
        horn.setInstrument(instrument);
    }

    private static void applyFirework(ItemMeta meta, ConfigurationSection spec, Logger logger, String where) {
        if (!(meta instanceof FireworkMeta firework)) return;

        if (spec.contains("duration")) firework.setPower(Math.max(0, Math.min(127, spec.getInt("duration"))));
        if (!spec.contains("colors")) return;

        try {
            FireworkEffect.Builder effect = FireworkEffect.builder()
                    .withColor(colors(spec.getStringList("colors")))
                    .withFade(colors(spec.getStringList("fade-colors")))
                    .flicker(spec.getBoolean("flicker"))
                    .trail(spec.getBoolean("trail"))
                    .with(FireworkEffect.Type.valueOf(spec.getString("shape", "BALL").toUpperCase(Locale.ROOT)));
            firework.addEffect(effect.build());
        } catch (IllegalArgumentException exception) {
            logger.warning("Invalid firework effect at " + where + ": " + exception.getMessage());
        }
    }

    private static List<Color> colors(List<String> names) {
        List<Color> colors = new ArrayList<>();
        for (String name : names) {
            colors.add(DyeColor.valueOf(name.trim().toUpperCase(Locale.ROOT)).getFireworkColor());
        }
        return colors;
    }

    private static void applyRecipes(ItemMeta meta, List<String> recipes, Logger logger, String where) {
        if (recipes.isEmpty() || !(meta instanceof KnowledgeBookMeta book)) return;

        for (String recipe : recipes) {
            NamespacedKey key = NamespacedKey.fromString(recipe.trim().toLowerCase(Locale.ROOT));
            if (key == null) {
                logger.warning("Invalid recipe '" + recipe + "' at " + where);
                continue;
            }
            book.addRecipe(key);
        }
    }
}
