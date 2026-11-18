package me.sbpro.cyberrtp.config;

import org.bukkit.Material;

/** The editable bounds shown in the /rtp admin menu (columns 1-6). */
public enum AdminSetting {
    MIN_X("Minimum X", Material.COMPASS),
    MAX_X("Maximum X", Material.COMPASS),
    MIN_Z("Minimum Z", Material.RECOVERY_COMPASS),
    MAX_Z("Maximum Z", Material.RECOVERY_COMPASS),
    MIN_Y("Minimum Y", Material.LADDER),
    MAX_Y("Maximum Y", Material.SCAFFOLDING);

    private final String displayName;
    private final Material icon;

    AdminSetting(String displayName, Material icon) {
        this.displayName = displayName;
        this.icon = icon;
    }

    public String displayName() {
        return displayName;
    }

    public Material icon() {
        return icon;
    }
}
