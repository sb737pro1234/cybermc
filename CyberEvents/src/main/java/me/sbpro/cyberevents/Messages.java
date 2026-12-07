package me.sbpro.cyberevents;

import java.util.List;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import me.sbpro.cyberevents.warzone.SafeZone;

public final class Messages {

    private Messages() {}

    public static final TextColor CUSTOM = TextColor.color(0xFFAA00);

    public static final Component PREFIX = Component.text()
            .append(Component.text("EVENTS", CUSTOM, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .build();

    public static final Component WARZONE_PREFIX = Component.text()
            .append(Component.text("WARZONE", NamedTextColor.RED, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .build();

    // Standard errors (unprefixed)
    public static final Component PLAYER_ONLY = Component.text(
            "You must be a player to use this command.",
            NamedTextColor.RED
    );

    public static final Component NO_PERMISSION = Component.text(
            "You do not have permission to use this command.",
            NamedTextColor.RED
    );

    public static final String USAGE_ADMIN = "/event admin warzonewand";

    public static Component usage(String usage) {
        return Component.text("Usage: " + usage, NamedTextColor.RED);
    }

    private static Component white(String text) {
        return Component.text(text, NamedTextColor.WHITE);
    }

    private static Component value(String text) {
        return Component.text(text, CUSTOM);
    }

    /** Item text: never italic. */
    private static Component plain(Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }

    private static String coords(int x, int y, int z) {
        return x + ", " + y + ", " + z;
    }

    // ---------------------------------------------------------------
    // Sounds
    // ---------------------------------------------------------------

    public static final Sound SOUND_WAND = Sound.sound(Key.key("ui.button.click"), Sound.Source.MASTER, 0.6F, 1.2F);
    public static final Sound SOUND_ZONE_SET = Sound.sound(Key.key("entity.experience_orb.pickup"), Sound.Source.MASTER, 0.8F, 1F);
    public static final Sound SOUND_BOUNCE = Sound.sound(Key.key("block.amethyst_block.hit"), Sound.Source.MASTER, 1F, 0.8F);
    public static final Sound SOUND_DENY = Sound.sound(Key.key("entity.villager.no"), Sound.Source.MASTER, 1F, 1F);

    // ---------------------------------------------------------------
    // Warzone wand
    // ---------------------------------------------------------------

    public static final Component WAND_NAME = plain(Component.text("Warzone Wand", NamedTextColor.RED, TextDecoration.BOLD));

    public static final List<Component> WAND_LORE = List.of(
            plain(Component.text("Left click", CUSTOM).append(Component.text(" a block to set point 1", NamedTextColor.GRAY))),
            plain(Component.text("Right click", CUSTOM).append(Component.text(" a block to set point 2", NamedTextColor.GRAY))),
            Component.empty(),
            plain(Component.text("Once both are set, that area becomes", NamedTextColor.GRAY)),
            plain(Component.text("the safe zone (full world height).", NamedTextColor.GRAY)),
            plain(Component.text("Hold it to see the current border.", NamedTextColor.GRAY))
    );

    public static final Component WAND_GIVEN = PREFIX.append(white("You've been given the "))
            .append(Component.text("Warzone Wand", NamedTextColor.RED))
            .append(white(". Left click point 1, right click point 2."));

    public static Component pointSet(int point, int x, int y, int z) {
        return PREFIX.append(white("Point " + point + " set to "))
                .append(value(coords(x, y, z)))
                .append(white("."));
    }

    public static Component pointSetWaiting(int point, int x, int y, int z) {
        int other = point == 1 ? 2 : 1;
        return pointSet(point, x, y, z)
                .append(Component.text(" Now set point " + other + ".", NamedTextColor.GRAY));
    }

    public static final Component POINTS_DIFFERENT_WORLDS = PREFIX.append(Component.text(
            "Both points must be in the same world. Set the other point again.", NamedTextColor.RED));

    public static Component zoneSet(SafeZone zone) {
        return PREFIX.append(white("Safe zone set in "))
                .append(value(zone.world()))
                .append(white(": "))
                .append(value((zone.maxX() - zone.minX() + 1) + " x " + (zone.maxZ() - zone.minZ() + 1)))
                .append(white(" blocks, from "))
                .append(value(zone.minX() + ", " + zone.minZ()))
                .append(white(" to "))
                .append(value(zone.maxX() + ", " + zone.maxZ()))
                .append(white("."));
    }

    // ---------------------------------------------------------------
    // Combat-tagged players
    // ---------------------------------------------------------------

    public static final Component CANT_ENTER = WARZONE_PREFIX.append(Component.text(
            "You can't enter the safe zone while you're in combat!", NamedTextColor.RED));

    public static final Component CANT_TELEPORT = WARZONE_PREFIX.append(Component.text(
            "You can't teleport into the safe zone while you're in combat!", NamedTextColor.RED));

    public static final Component PUSHED_OUT = WARZONE_PREFIX.append(Component.text(
            "You're in combat! You can't stay in the safe zone.", NamedTextColor.RED));
}
