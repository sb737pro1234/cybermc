package me.sbpro.dimensionlock;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;

import me.sbpro.dimensionlock.dimension.Dimension;
import me.sbpro.dimensionlock.util.Times;

public final class Messages {

    private Messages() {}

    public static final TextColor CUSTOM = TextColor.color(0x00AAFF);

    public static final Component PREFIX = Component.text()
            .append(Component.text("DIMENSIONS", CUSTOM, TextDecoration.BOLD))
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

    public static Component usage(String usage) {
        return Component.text("Usage: " + usage, NamedTextColor.RED);
    }

    private static Component info(Component body) {
        return PREFIX.append(body);
    }

    private static Component error(String text) {
        return PREFIX.append(Component.text(text, NamedTextColor.RED));
    }

    private static Component white(String text) {
        return Component.text(text, NamedTextColor.WHITE);
    }

    private static Component value(String text) {
        return Component.text(text, CUSTOM);
    }

    private static Component name(Dimension dimension) {
        return Component.text(dimension.displayName(), dimension.color());
    }

    /** Menu text: never italic. */
    private static Component plain(Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }

    private static Component gray(String text) {
        return plain(Component.text(text, NamedTextColor.GRAY));
    }

    private static Component until(Instant unlockAt) {
        return value(Times.duration(Duration.between(Instant.now(), unlockAt).toMillis()));
    }

    // ---------------------------------------------------------------
    // Sounds
    // ---------------------------------------------------------------

    public static final Sound SOUND_CLICK = Sound.sound(Key.key("ui.button.click"), Sound.Source.MASTER, 0.6F, 1.2F);
    public static final Sound SOUND_DENY = Sound.sound(Key.key("entity.villager.no"), Sound.Source.MASTER, 1F, 1F);
    public static final Sound SOUND_UNLOCK = Sound.sound(Key.key("ui.toast.challenge_complete"), Sound.Source.MASTER, 1F, 1F);

    // ---------------------------------------------------------------
    // Commands
    // ---------------------------------------------------------------

    public static final String USAGE_ADMIN = "/dimensions [admin|lock <dimension>|unlock <dimension>|bossbars <on|off>]";

    public static Component unknownDimension(String input) {
        return error("Unknown dimension '" + input + "'. Use overworld, nether or end.");
    }

    public static final Component STATUS_HEADER = info(white("Dimension status:"));

    // " • The Nether: Locked (unlocks in 2d 4h)"
    public static Component statusLine(Dimension dimension, boolean locked, Instant unlockAt) {
        Component line = Component.text(" • ", NamedTextColor.DARK_GRAY)
                .append(name(dimension))
                .append(white(": "))
                .append(locked ? Component.text("Locked", NamedTextColor.RED) : Component.text("Unlocked", NamedTextColor.GREEN));
        if (locked && unlockAt != null) {
            line = line.append(white(" (unlocks in ")).append(until(unlockAt)).append(white(")"));
        }
        return line;
    }

    public static Component locked(Dimension dimension) {
        return info(white("You locked ").append(name(dimension)).append(white(".")));
    }

    public static Component unlocked(Dimension dimension) {
        return info(white("You unlocked ").append(name(dimension)).append(white(".")));
    }

    public static Component alreadyLocked(Dimension dimension) {
        return error(dimension.displayName() + " is already locked.");
    }

    public static Component alreadyUnlocked(Dimension dimension) {
        return error(dimension.displayName() + " is already unlocked.");
    }

    public static Component bossBarsToggled(boolean enabled) {
        return info(white("Dimension bossbars are now ")
                .append(enabled ? Component.text("on", NamedTextColor.GREEN) : Component.text("off", NamedTextColor.RED))
                .append(white(".")));
    }

    public static Component timerSet(Dimension dimension, Instant unlockAt) {
        return info(name(dimension).append(white(" will unlock on ")).append(value(Times.date(unlockAt)))
                .append(white(" (UK time), in ")).append(until(unlockAt)).append(white(".")));
    }

    public static Component timerCleared(Dimension dimension) {
        return info(white("Removed the unlock timer for ").append(name(dimension)).append(white(". It stays locked.")));
    }

    public static final Component TIME_IN_PAST = error("That time has already passed. Pick a time in the future.");

    // ---------------------------------------------------------------
    // Lock enforcement
    // ---------------------------------------------------------------

    // "The Nether is locked. It unlocks in 2d 4h 13m 5s."
    public static Component denied(Dimension dimension, Instant unlockAt) {
        Component body = name(dimension).append(Component.text(" is locked.", NamedTextColor.RED));
        if (unlockAt != null) {
            body = body.append(Component.text(" It unlocks in ", NamedTextColor.RED)).append(until(unlockAt))
                    .append(Component.text(".", NamedTextColor.RED));
        }
        return info(body);
    }

    public static Component sentBack(Dimension dimension) {
        return info(name(dimension).append(Component.text(" is locked, so you were sent back.", NamedTextColor.RED)));
    }

    // ---------------------------------------------------------------
    // Unlocking
    // ---------------------------------------------------------------

    public static Component unlockBroadcast(Dimension dimension) {
        return info(name(dimension).append(white(" has been unlocked!")));
    }

    public static Title unlockTitle(Dimension dimension) {
        return Title.title(
                Component.text(dimension.displayName(), dimension.color(), TextDecoration.BOLD),
                white("is now unlocked!"),
                Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(4), Duration.ofSeconds(1))
        );
    }

    // ---------------------------------------------------------------
    // Bossbars
    // ---------------------------------------------------------------

    // "The Nether is locked." / "The Nether is locked. Unlocks in 2d 4h 13m 5s"
    public static Component bossBar(Dimension dimension, Instant unlockAt) {
        Component text = name(dimension).append(white(" is locked."));
        if (unlockAt != null) {
            text = text.append(white(" Unlocks in ")).append(until(unlockAt));
        }
        return text;
    }

    // ---------------------------------------------------------------
    // Menus
    // ---------------------------------------------------------------

    public static final Component FILLER_NAME = Component.text(" ");
    public static final Component ADMIN_TITLE = Component.text("Dimensions Admin", CUSTOM);
    public static final Component BACK_NAME = plain(Component.text("Back", NamedTextColor.RED));

    public static Component dimensionTitle(Dimension dimension) {
        return Component.text(dimension.displayName(), CUSTOM);
    }

    public static Component timeTitle(Dimension dimension) {
        return Component.text(dimension.displayName() + " unlock time", CUSTOM);
    }

    public static Component dimensionName(Dimension dimension) {
        return plain(Component.text(dimension.displayName(), dimension.color(), TextDecoration.BOLD));
    }

    public static List<Component> dimensionLore(boolean locked, Instant unlockAt, boolean clickToManage) {
        List<Component> lore = new ArrayList<>();
        lore.add(gray("Status: ").append(locked
                ? Component.text("Locked", NamedTextColor.RED)
                : Component.text("Unlocked", NamedTextColor.GREEN)));
        if (locked) {
            if (unlockAt != null) {
                lore.add(gray("Unlocks: ").append(value(Times.date(unlockAt))));
                lore.add(gray("In: ").append(until(unlockAt)));
            } else {
                lore.add(gray("Unlocks: ").append(white("No timer")));
            }
        }
        if (clickToManage) {
            lore.add(Component.empty());
            lore.add(plain(value("Click to manage")));
        }
        return lore;
    }

    public static Component bossBarsName(boolean enabled) {
        return plain(white("Bossbars: ").append(enabled
                ? Component.text("On", NamedTextColor.GREEN)
                : Component.text("Off", NamedTextColor.RED)));
    }

    public static final List<Component> BOSSBARS_LORE = List.of(
            gray("Shows everyone a bossbar for each"),
            gray("locked dimension, with its timer."),
            Component.empty(),
            plain(value("Click to toggle"))
    );

    public static Component lockToggleName(Dimension dimension, boolean locked) {
        return plain(locked
                ? Component.text("Unlock " + dimension.displayName(), NamedTextColor.GREEN)
                : Component.text("Lock " + dimension.displayName(), NamedTextColor.RED));
    }

    public static List<Component> lockToggleLore(boolean locked) {
        return locked
                ? List.of(gray("Unlocks it now and announces it"), gray("to everyone."), Component.empty(), plain(value("Click to unlock")))
                : List.of(gray("Players inside are sent back to"), gray("where they were before."), Component.empty(), plain(value("Click to lock")));
    }

    public static final Component TIMER_NAME = plain(value("Set unlock time"));

    public static List<Component> timerLore(Instant unlockAt, boolean locked) {
        List<Component> lore = new ArrayList<>();
        lore.add(gray("Current: ").append(unlockAt == null ? white("No timer") : value(Times.date(unlockAt))));
        if (!locked) lore.add(gray("Setting a time locks it until then."));
        lore.add(Component.empty());
        lore.add(plain(value("Click to set the day, month, year and time")));
        return lore;
    }

    public static final Component CLEAR_TIMER_NAME = plain(Component.text("Remove unlock timer", NamedTextColor.RED));
    public static final Component NO_TIMER_NAME = plain(Component.text("No unlock timer", NamedTextColor.GRAY));

    public static final List<Component> CLEAR_TIMER_LORE = List.of(
            gray("Keeps it locked with no timer."),
            Component.empty(),
            plain(value("Click to remove"))
    );

    // Time menu

    public static final Component PREVIEW_NAME = plain(value("Unlocks at"));

    public static List<Component> previewLore(Instant at) {
        boolean future = at.isAfter(Instant.now());
        return List.of(
                plain(white(Times.date(at) + " (UK time)")),
                future ? gray("In: ").append(until(at)) : plain(Component.text("This time has already passed.", NamedTextColor.RED))
        );
    }

    // "Day: 12"
    public static Component fieldName(String field, String current) {
        return plain(white(field + ": ").append(value(current)));
    }

    // "Click to set day unlocked"
    public static List<Component> fieldLore(String field) {
        return List.of(plain(value("Click to set " + field + " unlocked")));
    }

    public static final Component CONFIRM_NAME = plain(Component.text("Confirm", NamedTextColor.GREEN));

    public static List<Component> confirmLore(boolean locked) {
        return locked
                ? List.of(gray("Sets this as the unlock time."))
                : List.of(gray("Locks it now and unlocks it"), gray("at this time."));
    }

    public static Component pickerTitle(String field) {
        return Component.text("Pick the " + field, CUSTOM);
    }

    public static Component optionName(String label, boolean selected, boolean enabled) {
        return plain(Component.text(label, !enabled ? NamedTextColor.DARK_GRAY : selected ? NamedTextColor.GREEN : NamedTextColor.WHITE));
    }

    public static List<Component> optionLore(boolean selected, boolean enabled) {
        if (!enabled) return List.of(gray("Not in this month"));
        return List.of(selected ? plain(Component.text("Selected", NamedTextColor.GREEN)) : plain(value("Click to pick")));
    }
}
