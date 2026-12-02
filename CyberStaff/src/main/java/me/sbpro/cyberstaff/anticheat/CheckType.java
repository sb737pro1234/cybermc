package me.sbpro.cyberstaff.anticheat;

import java.util.Locale;

/** Every anticheat check. The id is used in anticheat.yml and the cyber_flags table. */
public enum CheckType {

    // Movement
    SPEED("Speed", Category.MOVEMENT, "Moving faster than possible."),
    FLY("Fly", Category.MOVEMENT, "Staying in the air or rising without a reason."),
    NO_FALL("NoFall", Category.MOVEMENT, "Claiming to be on the ground while in the air."),
    STEP("Step", Category.MOVEMENT, "Stepping up higher than a normal step."),
    SPIDER("Spider", Category.MOVEMENT, "Climbing walls or jumping higher than possible."),
    JESUS("Jesus", Category.MOVEMENT, "Walking on water or lava."),
    TIMER("Timer", Category.MOVEMENT, "Sending movement too often (speeding up the game)."),

    // Combat
    REACH("Reach", Category.COMBAT, "Hitting from too far away."),
    KILL_AURA("KillAura", Category.COMBAT, "Hitting without looking, or several targets at once."),
    AUTO_CLICKER("AutoClicker", Category.COMBAT, "Clicking too fast or too consistently."),

    // Mining
    XRAY("XRay", Category.MINING, "Finding too many hidden ores for the amount of stone mined."),

    // World
    FAST_BREAK("FastBreak", Category.WORLD, "Breaking blocks faster than possible."),
    FAST_PLACE("FastPlace", Category.WORLD, "Placing blocks too quickly."),
    SCAFFOLD("Scaffold", Category.WORLD, "Placing blocks without looking at them."),
    NUKER("Nuker", Category.WORLD, "Breaking many blocks at once, or out of reach.");

    public enum Category {
        MOVEMENT, COMBAT, MINING, WORLD
    }

    private final String displayName;
    private final Category category;
    private final String description;

    CheckType(String displayName, Category category, String description) {
        this.displayName = displayName;
        this.category = category;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public Category category() {
        return category;
    }

    public String description() {
        return description;
    }

    /** "kill-aura", "no-fall" ... */
    public String id() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static CheckType fromId(String id) {
        for (CheckType type : values()) {
            if (type.id().equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }
}
