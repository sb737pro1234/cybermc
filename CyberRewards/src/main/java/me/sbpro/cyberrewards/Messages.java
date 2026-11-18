package me.sbpro.cyberrewards;

import java.util.ArrayList;
import java.util.List;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import org.bukkit.Material;

public final class Messages {

    private Messages() {}

    public static final TextColor CUSTOM = TextColor.color(0xFFAA00);

    public static final Component PREFIX = Component.text()
            .append(Component.text("REWARDS", CUSTOM, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .build();

    /** Parses rewards.yml Display Names: & colour codes and &#RRGGBB hex. */
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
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

    // Sounds
    public static final Sound SOUND_CLAIM = Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 1F, 1.2F);
    public static final Sound SOUND_ERROR = Sound.sound(Key.key("entity.villager.no"), Sound.Source.MASTER, 1F, 1F);
    public static final Sound SOUND_AVAILABLE = Sound.sound(Key.key("entity.experience_orb.pickup"), Sound.Source.MASTER, 1F, 1F);

    // /dailylogin admin
    public static final Component USAGE_DAILYLOGIN = error("Usage: /dailylogin [setDay <day>|reload]");
    public static final Component USAGE_SET_DAY = error("Usage: /dailylogin setDay <day>");
    public static final Component NO_DAYS = error("There are no days set up in rewards.yml.");
    public static final Component DAILYLOGIN_RELOADED = info("Daily login rewards have been reloaded.");

    public static Component invalidDay(int days) {
        return error("Day must be a number from 1 to " + days + ".");
    }

    public static Component daySet(int day) {
        return PREFIX
                .append(Component.text("The daily login calendar is now on ", NamedTextColor.WHITE))
                .append(Component.text("Day " + day, CUSTOM))
                .append(Component.text(". The next day starts at midnight.", NamedTextColor.WHITE));
    }

    // Claiming
    public static final Component ALREADY_CLAIMED = PREFIX.append(Component.text("You have already claimed today's reward.", NamedTextColor.RED));
    public static final Component DAY_MISSED = PREFIX.append(Component.text("You missed this day's reward.", NamedTextColor.RED));

    public static Component dayClaimed(int day, String displayName) {
        return PREFIX
                .append(Component.text("You claimed the ", NamedTextColor.WHITE))
                .append(Component.text("Day " + day, CUSTOM))
                .append(Component.text(" reward", NamedTextColor.WHITE))
                .append(displayName == null
                        ? Component.empty()
                        : Component.text(": ", NamedTextColor.WHITE).append(legacy(displayName)))
                .append(Component.text("!", NamedTextColor.WHITE));
    }

    public static Component dayLocked(int daysLeft) {
        return PREFIX
                .append(Component.text("This reward unlocks in ", NamedTextColor.RED))
                .append(Component.text(daysLeft + (daysLeft == 1 ? " day" : " days"), CUSTOM))
                .append(Component.text(".", NamedTextColor.RED));
    }

    // Notifications (click to open the calendar)
    private static final Component OPEN_MENU_LINK = Component.text("/dailylogin", CUSTOM, TextDecoration.UNDERLINED)
            .clickEvent(ClickEvent.runCommand("/dailylogin"))
            .hoverEvent(HoverEvent.showText(Component.text("Click to open the daily login calendar", NamedTextColor.GRAY)));

    public static Component rewardWaiting(int day) {
        return PREFIX
                .append(Component.text("Your ", NamedTextColor.WHITE))
                .append(Component.text("Day " + day, CUSTOM))
                .append(Component.text(" daily login reward is ready! Claim it with ", NamedTextColor.WHITE))
                .append(OPEN_MENU_LINK)
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    // Menu
    public static final Component DAILYLOGIN_TITLE = Component.text("Daily Login", CUSTOM, TextDecoration.BOLD);

    public static final Material CLAIMABLE_MATERIAL = Material.CHEST_MINECART;
    public static final Material CLAIMED_MATERIAL = Material.MINECART;
    public static final Material LOCKED_MATERIAL = Material.FURNACE_MINECART;
    public static final Material MISSED_MATERIAL = Material.HOPPER_MINECART;

    public static Component dayName(int day) {
        return item("Day " + day, CUSTOM).decorate(TextDecoration.BOLD);
    }

    public static List<Component> dayLoreClaimable(String displayName) {
        List<Component> lore = baseLore("Claimable", NamedTextColor.GREEN, displayName);
        lore.add(Component.empty());
        lore.add(item("Click to claim!", NamedTextColor.GREEN));
        return lore;
    }

    public static List<Component> dayLoreClaimed(String displayName) {
        return baseLore("Claimed", NamedTextColor.GOLD, displayName);
    }

    public static List<Component> dayLoreMissed(String displayName) {
        return baseLore("Missed", NamedTextColor.RED, displayName);
    }

    public static List<Component> dayLoreLocked(String displayName, int daysLeft) {
        List<Component> lore = baseLore("Locked", NamedTextColor.RED, displayName);
        lore.add(loreGray("Unlocks in: ").append(item(daysLeft + (daysLeft == 1 ? " day" : " days"), CUSTOM)));
        return lore;
    }

    private static List<Component> baseLore(String status, NamedTextColor statusColor, String displayName) {
        List<Component> lore = new ArrayList<>();
        lore.add(loreGray("Status: ").append(item(status, statusColor)));
        lore.add(Component.empty());
        lore.add(loreGray("Reward:"));
        lore.add(item(" ◆ ", CUSTOM).append(displayName == null
                ? item("Nothing", NamedTextColor.GRAY)
                : legacy(displayName)));
        return lore;
    }

    private static Component legacy(String text) {
        return LEGACY.deserialize(text).colorIfAbsent(NamedTextColor.WHITE).decoration(TextDecoration.ITALIC, false);
    }

    private static Component info(String text) {
        return PREFIX.append(Component.text(text, NamedTextColor.WHITE));
    }

    private static Component error(String text) {
        return Component.text(text, NamedTextColor.RED);
    }

    private static Component item(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static Component loreGray(String text) {
        return item(text, NamedTextColor.GRAY);
    }
}
