package me.sbpro.cyberstaff.sus;

import org.bukkit.Material;

import java.util.List;

/**
 * The SUS reasons staff can pick (separate from punishment reasons, which include things
 * like swearing that you can't be "suspected" of). "Other" still lets staff type their own.
 */
public final class SusReasons {

    public record Reason(String name, Material icon) {
    }

    public static final List<Reason> ALL = List.of(
            new Reason("ESP", Material.SPYGLASS),
            new Reason("Combat Hacks", Material.IRON_SWORD),
            new Reason("XRay", Material.DIAMOND_ORE),
            new Reason("Movement Hacks", Material.FEATHER),
            new Reason("Autoclicking", Material.STONE_BUTTON),
            new Reason("Macros", Material.REPEATER),
            new Reason("Building Hacks", Material.SCAFFOLDING),
            new Reason("Duping / Exploits", Material.CHEST),
            new Reason("Alt / Ban Evasion", Material.NAME_TAG)
    );

    private SusReasons() {
    }
}
