package me.sbpro.cyberstaff.vanish;

import java.util.Locale;
import java.util.Optional;

/**
 * Per-staff toggles for what is allowed while vanished.
 * Toggled in the /vanish menu; saved in vanish.yml.
 */
public enum VanishRule {

    /** Pick up items and arrows. */
    PICKUP("pickup", false, "Item Pickup", "Pick up items and arrows"),

    /** Take damage from players, mobs and the world. */
    DAMAGE("damage", false, "Take Damage", "Take damage from players, mobs and the world"),

    /** Mobs can target you. */
    MOBS("mobs", false, "Mob Targeting", "Mobs can target you"),

    /** Trigger pressure plates, tripwires and trample farmland. */
    INTERACT("interact", false, "Interact", "Trigger pressure plates, tripwires, farmland and sculk"),

    /** Open chests, barrels and shulkers silently (view only). Sneak to open normally. */
    SILENT_CONTAINERS("silentchests", true, "Silent Chests", "Open chests silently (view only); sneak to open normally"),

    /** Place and break blocks, silently (no sounds or particles for other players). Off = can't build. */
    BUILD("build", true, "Place & Break", "Place and break blocks silently (no sounds or particles)"),

    /** Hit, damage and right-click entities (mobs, players, villagers, item frames, armour stands...). */
    ENTITIES("entities", false, "Hit & Use Entities", "Hit, damage and right-click mobs, players and other entities");

    private final String id;
    private final boolean defaultValue;
    private final String label;
    private final String description;

    VanishRule(String id, boolean defaultValue, String label, String description) {
        this.id = id;
        this.defaultValue = defaultValue;
        this.label = label;
        this.description = description;
    }

    public String id() {
        return id;
    }

    public boolean defaultValue() {
        return defaultValue;
    }

    /** Short name shown on the /vanish menu button. */
    public String label() {
        return label;
    }

    public String description() {
        return description;
    }

    public static Optional<VanishRule> fromId(String input) {
        String id = input.toLowerCase(Locale.ROOT);
        for (VanishRule rule : values()) {
            if (rule.id.equals(id)) {
                return Optional.of(rule);
            }
        }
        return Optional.empty();
    }
}
