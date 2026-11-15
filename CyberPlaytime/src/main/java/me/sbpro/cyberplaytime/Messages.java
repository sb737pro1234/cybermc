package me.sbpro.cyberplaytime;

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

import org.bukkit.Material;

import me.sbpro.cyberplaytime.rewards.Milestone;
import me.sbpro.cyberplaytime.util.PlaytimeFormatter;

public final class Messages {

    private Messages() {}

    public static final TextColor CUSTOM = TextColor.color(0x9D00FF);

    public static final Component PREFIX = Component.text()
            .append(Component.text("PLAYTIME", CUSTOM, TextDecoration.BOLD))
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

    public static final Component PLAYER_NOT_FOUND = error("Player not found.");

    // Commands
    public static final Component PLAYTOP_RELOADED = info("Playtime Top has been reloaded.");

    // Menu titles
    public static final Component PLAYTOP_TITLE = Component.text("Playtime Top", CUSTOM);

    // Menu items
    public static final Component YOUR_PLAYTIME_NAME = item("Your Playtime", CUSTOM);
    public static final Component UNRANKED_LINE = loreValue("Position", Component.text("Unranked", CUSTOM));

    private static Component info(String text) {
        return PREFIX.append(Component.text(text, NamedTextColor.WHITE));
    }

    private static Component error(String text) {
        return Component.text(text, NamedTextColor.RED);
    }

    private static Component item(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static Component loreValue(String label, Component value) {
        return Component.text(label + ": ", NamedTextColor.WHITE)
                .append(value)
                .decoration(TextDecoration.ITALIC, false);
    }

    /** Blank lore line. */
    public static Component blankLore() {
        return Component.empty();
    }

    // /playtime

    public static Component playtime(String playtime) {
        return PREFIX
                .append(Component.text("Your playtime is ", NamedTextColor.WHITE))
                .append(Component.text(playtime, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component playtimeOther(String playerName, String playtime) {
        return PREFIX
                .append(Component.text(playerName, CUSTOM))
                .append(Component.text("'s playtime is ", NamedTextColor.WHITE))
                .append(Component.text(playtime, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    // /playtop menu

    public static Component topPlayerName(int position, String playerName) {
        return Component.text(playerName + " (", NamedTextColor.WHITE)
                .append(Component.text("#" + position, CUSTOM))
                .append(Component.text(")", NamedTextColor.WHITE))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component playtimeLine(String playtime) {
        return loreValue("Playtime", Component.text(playtime, CUSTOM));
    }

    public static Component positionLine(int position) {
        return position > 0
                ? loreValue("Position", Component.text("#" + position, CUSTOM))
                : UNRANKED_LINE;
    }

    // Rewards: sounds
    public static final Sound SOUND_CLAIM = Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 1F, 1.2F);
    public static final Sound SOUND_ERROR = Sound.sound(Key.key("entity.villager.no"), Sound.Source.MASTER, 1F, 1F);
    public static final Sound SOUND_AVAILABLE = Sound.sound(Key.key("entity.experience_orb.pickup"), Sound.Source.MASTER, 1F, 1F);

    // Rewards: commands
    public static final Component USAGE_REWARDS = error("Usage: /playtime rewards [reset <player> [milestone]]");
    public static final Component INVALID_MILESTONE = error("That milestone could not be found.");

    /** milestone == null means all milestones. */
    public static Component rewardsReset(String player, Milestone milestone) {
        return PREFIX
                .append(Component.text("Reset ", NamedTextColor.WHITE))
                .append(milestone == null
                        ? Component.text("all playtime rewards", CUSTOM)
                        : Component.text("the ", NamedTextColor.WHITE)
                                .append(Component.text(milestone.name(), CUSTOM))
                                .append(Component.text(" reward", NamedTextColor.WHITE)))
                .append(Component.text(" for ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    // Rewards: claiming
    public static final Component ALREADY_CLAIMED = PREFIX.append(Component.text("You have already claimed this reward.", NamedTextColor.RED));

    public static Component milestoneClaimed(Milestone milestone) {
        return PREFIX
                .append(Component.text("You claimed the ", NamedTextColor.WHITE))
                .append(Component.text(milestone.name(), CUSTOM))
                .append(Component.text(" playtime reward!", NamedTextColor.WHITE));
    }

    public static Component milestoneLocked(Milestone milestone, long ticksLeft) {
        return PREFIX
                .append(Component.text("You need ", NamedTextColor.RED))
                .append(Component.text(PlaytimeFormatter.format(ticksLeft), CUSTOM))
                .append(Component.text(" more playtime to claim this reward.", NamedTextColor.RED));
    }

    // Rewards: notifications (click to open the menu)
    private static final Component OPEN_MENU_LINK = Component.text("/playtime rewards", CUSTOM, TextDecoration.UNDERLINED)
            .clickEvent(ClickEvent.runCommand("/playtime rewards"))
            .hoverEvent(HoverEvent.showText(Component.text("Click to open the rewards menu", NamedTextColor.GRAY)));

    public static Component milestoneUnlocked(Milestone milestone) {
        return PREFIX
                .append(Component.text("You reached ", NamedTextColor.WHITE))
                .append(Component.text(milestone.name(), CUSTOM))
                .append(Component.text(" of playtime! Claim your reward with ", NamedTextColor.WHITE))
                .append(OPEN_MENU_LINK)
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    /** Action bar shown alongside the chat message when a milestone unlocks. */
    public static Component milestoneUnlockedActionBar(Milestone milestone) {
        return PREFIX
                .append(Component.text("You reached ", NamedTextColor.WHITE))
                .append(Component.text(milestone.name(), CUSTOM))
                .append(Component.text(" of playtime!", NamedTextColor.WHITE));
    }

    public static Component rewardsWaiting(int count) {
        return PREFIX
                .append(Component.text("You have ", NamedTextColor.WHITE))
                .append(Component.text(count + (count == 1 ? " playtime reward" : " playtime rewards"), CUSTOM))
                .append(Component.text(" to claim! Use ", NamedTextColor.WHITE))
                .append(OPEN_MENU_LINK)
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    // Rewards: menu
    public static final Component REWARDS_TITLE = Component.text("Playtime Rewards", CUSTOM, TextDecoration.BOLD);

    public static final Material CLAIMABLE_MATERIAL = Material.LIME_DYE;
    public static final Material CLAIMED_MATERIAL = Material.GRAY_DYE;
    public static final Material LOCKED_MATERIAL = Material.RED_DYE;

    /** Length of the progress bar on locked milestones, in characters. */
    private static final int PROGRESS_BAR_LENGTH = 20;

    public static Component milestoneName(Milestone milestone) {
        return item(milestone.name(), CUSTOM).decorate(TextDecoration.BOLD);
    }

    public static List<Component> milestoneLoreClaimable(Milestone milestone) {
        List<Component> lore = new ArrayList<>();
        lore.add(loreGray("Status: ").append(item("Claimable", NamedTextColor.GREEN)));
        lore.add(requiredLine(milestone));
        lore.add(Component.empty());
        lore.addAll(rewardLines(milestone));
        lore.add(Component.empty());
        lore.add(item("Click to claim!", NamedTextColor.GREEN));
        return lore;
    }

    public static List<Component> milestoneLoreClaimed(Milestone milestone) {
        List<Component> lore = new ArrayList<>();
        lore.add(loreGray("Status: ").append(item("Claimed", NamedTextColor.GOLD)));
        lore.add(requiredLine(milestone));
        lore.add(Component.empty());
        lore.addAll(rewardLines(milestone));
        return lore;
    }

    public static List<Component> milestoneLoreLocked(Milestone milestone, long playtimeTicks) {
        long required = milestone.requiredTicks();
        long left = Math.max(0, required - playtimeTicks);

        List<Component> lore = new ArrayList<>();
        lore.add(loreGray("Status: ").append(item("Locked", NamedTextColor.RED)));
        lore.add(requiredLine(milestone));
        lore.add(loreGray("Time left: ").append(item(PlaytimeFormatter.format(left), CUSTOM)));
        lore.add(progressBar(playtimeTicks, required));
        lore.add(Component.empty());
        lore.addAll(rewardLines(milestone));
        return lore;
    }

    public static List<Component> rewardsInfoLore(long playtimeTicks, int claimed, int total) {
        return List.of(
                blankLore(),
                playtimeLine(PlaytimeFormatter.format(playtimeTicks)),
                loreValue("Rewards claimed", Component.text(claimed + "/" + total, CUSTOM))
        );
    }

    private static Component requiredLine(Milestone milestone) {
        return loreGray("Required: ").append(item(PlaytimeFormatter.format(milestone.requiredTicks()) + " playtime", CUSTOM));
    }

    private static List<Component> rewardLines(Milestone milestone) {
        List<Component> lines = new ArrayList<>();
        lines.add(loreGray("Rewards:"));
        for (String reward : milestone.rewards()) {
            lines.add(item(" ◆ ", CUSTOM).append(item(reward, NamedTextColor.WHITE)));
        }
        return lines;
    }

    /** e.g. ||||||||||||-------- 60% */
    private static Component progressBar(long current, long required) {
        double progress = required <= 0 ? 1 : Math.min(1, (double) current / required);
        int filled = (int) Math.floor(progress * PROGRESS_BAR_LENGTH);

        return item("|".repeat(filled), NamedTextColor.GREEN)
                .append(item("|".repeat(PROGRESS_BAR_LENGTH - filled), NamedTextColor.DARK_GRAY))
                .append(item(" " + (int) Math.floor(progress * 100) + "%", NamedTextColor.GRAY));
    }

    private static Component loreGray(String text) {
        return item(text, NamedTextColor.GRAY);
    }
}
