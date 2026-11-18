package me.sbpro.cyberrtp.config;

import org.bukkit.Material;
import org.bukkit.World;

public enum RtpDimension {
    OVERWORLD("overworld", "Overworld", "world", Material.GRASS_BLOCK, World.Environment.NORMAL, 11),
    NETHER("nether", "Nether", "world_nether", Material.NETHERRACK, World.Environment.NETHER, 13),
    END("end", "End", "world_the_end", Material.END_STONE, World.Environment.THE_END, 15);

    private final String key;
    private final String displayName;
    private final String defaultWorld;
    private final Material icon;
    private final World.Environment environment;
    private final int rtpSlot;

    RtpDimension(String key, String displayName, String defaultWorld, Material icon,
                 World.Environment environment, int rtpSlot) {
        this.key = key;
        this.displayName = displayName;
        this.defaultWorld = defaultWorld;
        this.icon = icon;
        this.environment = environment;
        this.rtpSlot = rtpSlot;
    }

    /** Key under {@code dimensions.} in config.yml. */
    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public String defaultWorld() {
        return defaultWorld;
    }

    public Material icon() {
        return icon;
    }

    public World.Environment environment() {
        return environment;
    }

    /** Slot of this dimension in the /rtp menu. */
    public int rtpSlot() {
        return rtpSlot;
    }

    /** Dimension for a config/command key (case-insensitive), or null. */
    public static RtpDimension fromKey(String key) {
        for (RtpDimension dimension : values()) {
            if (dimension.key.equalsIgnoreCase(key)) {
                return dimension;
            }
        }
        return null;
    }

    public static RtpDimension fromRtpSlot(int slot) {
        for (RtpDimension dimension : values()) {
            if (dimension.rtpSlot == slot) {
                return dimension;
            }
        }
        return null;
    }
}
