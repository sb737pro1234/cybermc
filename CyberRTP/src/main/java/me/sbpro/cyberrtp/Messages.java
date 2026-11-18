package me.sbpro.cyberrtp;

import java.util.List;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import org.bukkit.Material;

import me.sbpro.cyberrtp.config.AdminSetting;
import me.sbpro.cyberrtp.config.RtpDimension;

public final class Messages {

    private Messages() {}

    public static final TextColor CUSTOM = TextColor.color(0x00AAFF);

    public static final Component PREFIX = Component.text()
            .append(Component.text("RTP", CUSTOM, TextDecoration.BOLD))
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

    /** Shown for unknown /rtp arguments; admins also see the admin option. */
    public static Component usage(boolean admin) {
        return Component.text(admin
                ? "Usage: /rtp [overworld|nether|end|admin]"
                : "Usage: /rtp [overworld|nether|end]", NamedTextColor.RED);
    }

    private static Component info(String text) {
        return PREFIX.append(Component.text(text, NamedTextColor.WHITE));
    }

    private static Component error(String text) {
        return PREFIX.append(Component.text(text, NamedTextColor.RED));
    }

    private static Component item(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static Component loreValue(String label, Component value) {
        return item(label + ": ", NamedTextColor.GRAY)
                .append(value)
                .decoration(TextDecoration.ITALIC, false);
    }

    private static Component status(boolean enabled) {
        return enabled ? item("Enabled", NamedTextColor.GREEN) : item("Disabled", NamedTextColor.RED);
    }

    // ---------------------------------------------------------------
    // Sounds
    // ---------------------------------------------------------------

    public static final Sound SOUND_CANCEL = Sound.sound(Key.key("entity.villager.no"), Sound.Source.MASTER, 1F, 0.75F);

    /** Countdown tick; pitch rises each second. */
    public static Sound countdownSound(float pitch) {
        return Sound.sound(Key.key("block.note_block.pling"), Sound.Source.MASTER, 1F, pitch);
    }

    // ---------------------------------------------------------------
    // /rtp menu
    // ---------------------------------------------------------------

    public static final Component RTP_TITLE = Component.text("Random Teleport", CUSTOM);

    public static Component dimensionName(RtpDimension dimension) {
        return item(dimension.displayName(), CUSTOM).decorate(TextDecoration.BOLD);
    }

    public static List<Component> rtpIconLore(boolean enabled) {
        return enabled
                ? List.of(item("Click to teleport to a random location.", NamedTextColor.WHITE))
                : List.of(item("Random teleport is disabled here.", NamedTextColor.RED));
    }

    // ---------------------------------------------------------------
    // Teleporting
    // ---------------------------------------------------------------

    public static Component countdownActionBar(int seconds) {
        return PREFIX
                .append(Component.text("Teleporting in ", NamedTextColor.WHITE))
                .append(Component.text(seconds, CUSTOM))
                .append(Component.text("s", NamedTextColor.WHITE));
    }

    public static final Component TELEPORTING_ACTION_BAR = info("Teleporting...");

    public static final Component TELEPORTED = info("You teleported to a random location.");
    public static final Component NO_SAFE_LOCATION = error("Could not find a safe random location. Please try again.");
    public static final Component TELEPORT_FAILED = error("Teleport failed. Please try again.");
    public static final Component CANCELLED_MOVED = error("Teleport cancelled because you moved.");

    public static Component dimensionDisabled(RtpDimension dimension) {
        return error("Random teleport is disabled in the " + dimension.displayName() + ".");
    }

    public static Component worldNotLoaded(RtpDimension dimension) {
        return error("The " + dimension.displayName() + " world is not loaded.");
    }

    // ---------------------------------------------------------------
    // /rtp admin menu
    // ---------------------------------------------------------------

    public static final Component ADMIN_TITLE = Component.text("RTP Settings", CUSTOM);

    public static final Material ENABLED_MATERIAL = Material.LIME_DYE;
    public static final Material DISABLED_MATERIAL = Material.GRAY_DYE;

    public static List<Component> adminDimensionLore(String worldName, boolean enabled) {
        return List.of(
                loreValue("World", item(worldName, CUSTOM)),
                Component.empty(),
                loreValue("Status", status(enabled))
        );
    }

    public static Component settingName(AdminSetting setting) {
        return item(setting.displayName(), CUSTOM).decorate(TextDecoration.BOLD);
    }

    public static List<Component> settingLore(RtpDimension dimension, int value) {
        return List.of(
                loreValue("Dimension", item(dimension.displayName(), NamedTextColor.WHITE)),
                loreValue("Value", item(String.valueOf(value), CUSTOM)),
                Component.empty(),
                item("Click to edit.", NamedTextColor.WHITE)
        );
    }

    public static Component toggleName(boolean enabled) {
        return status(enabled).decorate(TextDecoration.BOLD);
    }

    public static List<Component> toggleLore(RtpDimension dimension) {
        return List.of(
                loreValue("Dimension", item(dimension.displayName(), NamedTextColor.WHITE)),
                Component.empty(),
                item("Click to toggle.", NamedTextColor.WHITE)
        );
    }

    // ---------------------------------------------------------------
    // /rtp admin editing
    // ---------------------------------------------------------------

    public static final Component EDIT_CANCELLED = error("Setting edit cancelled.");
    public static final Component INVALID_NUMBER = error("Please enter a valid whole number.");

    public static Component dimensionToggled(RtpDimension dimension, boolean enabled) {
        return PREFIX
                .append(Component.text(dimension.displayName(), CUSTOM))
                .append(Component.text(" RTP is now ", NamedTextColor.WHITE))
                .append(enabled
                        ? Component.text("enabled", NamedTextColor.GREEN)
                        : Component.text("disabled", NamedTextColor.RED))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component enterValue(RtpDimension dimension, AdminSetting setting, int current) {
        return PREFIX
                .append(Component.text("Type a new ", NamedTextColor.WHITE))
                .append(Component.text(dimension.displayName() + " " + setting.displayName(), CUSTOM))
                .append(Component.text(" in chat (currently ", NamedTextColor.WHITE))
                .append(Component.text(current, CUSTOM))
                .append(Component.text("), or ", NamedTextColor.WHITE))
                .append(Component.text("cancel", NamedTextColor.RED))
                .append(Component.text(" to stop.", NamedTextColor.WHITE));
    }

    public static Component valueSaved(RtpDimension dimension, AdminSetting setting, int value) {
        return PREFIX
                .append(Component.text(dimension.displayName() + " " + setting.displayName(), CUSTOM))
                .append(Component.text(" set to ", NamedTextColor.WHITE))
                .append(Component.text(value, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }
}
