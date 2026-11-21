package me.sbpro.cybereconomyplus.auction;

import java.util.Set;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Browse menu filters, cycled with the Filter button. The icon is shown on that button. */
public enum AuctionCategory {

    ALL("All Items", Material.COMPASS),
    BLOCKS("Blocks", Material.GRASS_BLOCK),
    TOOLS("Tools", Material.DIAMOND_PICKAXE),
    COMBAT("Combat", Material.DIAMOND_SWORD),
    FOOD("Food", Material.GOLDEN_CARROT),
    POTIONS("Potions", Material.POTION),
    BOOKS("Books", Material.ENCHANTED_BOOK),
    INGREDIENTS("Ingredients", Material.BLAZE_POWDER),
    UTILITIES("Utilities", Material.ENDER_CHEST);

    private static final Set<Material> INGREDIENT_ITEMS = Set.of(
            Material.BLAZE_POWDER, Material.BLAZE_ROD, Material.GUNPOWDER, Material.STRING, Material.SPIDER_EYE,
            Material.FERMENTED_SPIDER_EYE, Material.GLISTERING_MELON_SLICE, Material.GHAST_TEAR, Material.MAGMA_CREAM,
            Material.RABBIT_FOOT, Material.PHANTOM_MEMBRANE, Material.SUGAR, Material.REDSTONE, Material.GLOWSTONE_DUST,
            Material.NETHER_WART, Material.BREEZE_ROD
    );

    private static final Set<Material> UTILITY_ITEMS = Set.of(
            Material.ENDER_CHEST, Material.CHEST, Material.BARREL, Material.ELYTRA, Material.LEAD, Material.NAME_TAG,
            Material.COMPASS, Material.RECOVERY_COMPASS, Material.CLOCK, Material.TOTEM_OF_UNDYING, Material.ENDER_PEARL,
            Material.FIREWORK_ROCKET, Material.SADDLE
    );

    private final String displayName;
    private final Material icon;

    AuctionCategory(String displayName, Material icon) {
        this.displayName = displayName;
        this.icon = icon;
    }

    public String displayName() {
        return displayName;
    }

    public Material icon() {
        return icon;
    }

    public AuctionCategory next() {
        AuctionCategory[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public AuctionCategory previous() {
        AuctionCategory[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }

    public boolean matches(ItemStack item) {
        Material material = item.getType();
        String name = material.name();

        return switch (this) {
            case ALL -> true;
            case BLOCKS -> material.isBlock() && !UTILITY_ITEMS.contains(material) && !name.endsWith("SHULKER_BOX");
            case TOOLS -> name.endsWith("_PICKAXE") || name.endsWith("_SHOVEL") || name.endsWith("_HOE")
                    || (name.endsWith("_AXE") && !name.endsWith("_PICKAXE"))
                    || material == Material.SHEARS || material == Material.FLINT_AND_STEEL
                    || material == Material.FISHING_ROD || material == Material.BRUSH;
            case COMBAT -> name.endsWith("_SWORD") || name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
                    || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS") || name.endsWith("_SPEAR")
                    || material == Material.BOW || material == Material.CROSSBOW || material == Material.TRIDENT
                    || material == Material.SHIELD || material == Material.MACE || name.endsWith("ARROW");
            case FOOD -> material.isEdible();
            case POTIONS -> material == Material.POTION || material == Material.SPLASH_POTION
                    || material == Material.LINGERING_POTION;
            case BOOKS -> material == Material.BOOK || material == Material.WRITABLE_BOOK
                    || material == Material.WRITTEN_BOOK || material == Material.ENCHANTED_BOOK;
            case INGREDIENTS -> INGREDIENT_ITEMS.contains(material);
            case UTILITIES -> UTILITY_ITEMS.contains(material) || name.endsWith("SHULKER_BOX");
        };
    }
}
