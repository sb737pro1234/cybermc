package me.sbpro.dimensionlock.dimension;

import java.util.Locale;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.format.TextColor;

import org.bukkit.Material;
import org.bukkit.World;

/** A dimension type. A lock covers every world of that type. */
public enum Dimension {

    OVERWORLD("overworld", "Overworld", World.Environment.NORMAL, TextColor.color(0x55FF55), BossBar.Color.GREEN, Material.GRASS_BLOCK),
    NETHER("nether", "The Nether", World.Environment.NETHER, TextColor.color(0xFF5555), BossBar.Color.RED, Material.NETHERRACK),
    END("end", "The End", World.Environment.THE_END, TextColor.color(0xFFFF55), BossBar.Color.YELLOW, Material.END_STONE);

    private final String id;
    private final String displayName;
    private final World.Environment environment;
    private final TextColor color;
    private final BossBar.Color barColor;
    private final Material icon;

    Dimension(String id, String displayName, World.Environment environment, TextColor color, BossBar.Color barColor, Material icon) {
        this.id = id;
        this.displayName = displayName;
        this.environment = environment;
        this.color = color;
        this.barColor = barColor;
        this.icon = icon;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public TextColor color() {
        return color;
    }

    public BossBar.Color barColor() {
        return barColor;
    }

    public Material icon() {
        return icon;
    }

    /** The dimension a world belongs to, or null for custom worlds. */
    public static Dimension of(World world) {
        if (world == null) return null;
        for (Dimension dimension : values()) {
            if (dimension.environment == world.getEnvironment()) return dimension;
        }
        return null;
    }

    /** "overworld", "nether", "end" (plus a few aliases), or null. */
    public static Dimension parse(String input) {
        return switch (input.toLowerCase(Locale.ROOT)) {
            case "overworld", "world", "normal" -> OVERWORLD;
            case "nether", "the_nether", "thenether" -> NETHER;
            case "end", "the_end", "theend" -> END;
            default -> null;
        };
    }
}
