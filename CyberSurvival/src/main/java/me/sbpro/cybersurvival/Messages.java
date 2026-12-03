package me.sbpro.cybersurvival;

import me.sbpro.cybersurvival.commands.ranks.Rank;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import net.kyori.adventure.title.Title;
import org.bukkit.Material;

import java.time.Duration;
import java.util.List;

public final class Messages {

    public static final TextColor CUSTOM = TextColor.color(0x00AAFF);

    public static final Component PREFIX = Component.text()
            .append(Component.text("CYBER", CUSTOM, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .build();

    // Used for /hub so the message reads as coming from the hub
    public static final Component HUB_PREFIX = Component.text()
            .append(Component.text("HUB", CUSTOM, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .build();

    public static final Component SENDING_TO_HUB = HUB_PREFIX
            .append(Component.text("Sending you to ", NamedTextColor.WHITE))
            .append(Component.text("Hub", CUSTOM))
            .append(Component.text("...", NamedTextColor.WHITE));

    // Tab layout: last slot of a full group
    public static Component tabMorePlayers(int count) {
        return Component.text("... and " + count + " more", NamedTextColor.WHITE);
    }

    // Join title (shown on every join)
    public static final Component JOIN_TITLE = Component.text("CyberMC", CUSTOM, TextDecoration.BOLD);

    public static Component joinSubtitle(String player) {
        return Component.text()
                .append(Component.text("Welcome to ", NamedTextColor.WHITE))
                .append(Component.text("CyberMC ", CUSTOM))
                .append(Component.text(player + "!", NamedTextColor.WHITE))
                .build();
    }

    public static Title joinTitle(String player) {
        return Title.title(JOIN_TITLE, joinSubtitle(player), Title.Times.times(
                Duration.ofMillis(500), Duration.ofMillis(3000), Duration.ofMillis(1000)));
    }

    // Standard errors (unprefixed)
    public static final Component PLAYER_ONLY = Component.text(
            "You must be a player to use this command.",
            NamedTextColor.RED
    );

    public static final Component NO_PERMISSION = Component.text(
            "You do not have permission to use this command.",
            NamedTextColor.RED
    );

    // Commands
    public static final Component ECONOMY_UNAVAILABLE = error("The economy system is currently unavailable.");
    public static final Component BALTOP_RELOADED = info("Balance Top messages have been reloaded.");
    public static final Component USAGE_CUSTOM_ENCHANT = error("Usage: /customenchant give <player> <enchant>");
    public static final Component PLAYER_NOT_FOUND = error("Player not found.");
    public static final Component NOT_HOLDING_ITEM = error("That player is not holding an item.");
    public static final Component AUTOSMELT_PICKAXES_ONLY = error("AutoSmelt can only be applied to pickaxes.");
    public static final Component ALREADY_HAS_AUTOSMELT = error("That item already has AutoSmelt.");
    public static final Component UNKNOWN_ENCHANT = error("Unknown enchant.");
    public static final Component PICKAXE_ENCHANTED = Component.text("Your pickaxe has been enchanted with ", NamedTextColor.WHITE)
            .append(Component.text("AutoSmelt", NamedTextColor.GOLD))
            .append(Component.text(".", NamedTextColor.WHITE));

    public static final Component PLAYERS_SHOWN = PREFIX
            .append(Component.text("✔ Players are now ", NamedTextColor.WHITE))
            .append(Component.text("shown", NamedTextColor.GREEN, TextDecoration.BOLD))
            .append(Component.text(".", NamedTextColor.WHITE));
    public static final Component PLAYERS_HIDDEN = PREFIX
            .append(Component.text("✔ Players are now ", NamedTextColor.WHITE))
            .append(Component.text("hidden", NamedTextColor.RED, TextDecoration.BOLD))
            .append(Component.text(".", NamedTextColor.WHITE));

    // /cybersurvival
    public static final Component CONFIG_RELOADED = info("CyberSurvival config has been reloaded.");
    public static final Component GAMERULES_DISABLED = info("Gamerules are disabled in the config, no worlds were changed.");

    public static final Component GAMERULE_CONFIG_NOTICE = PREFIX
            .append(Component.text("Reminder: ", NamedTextColor.WHITE))
            .append(Component.text("pvp", CUSTOM))
            .append(Component.text(" and ", NamedTextColor.WHITE))
            .append(Component.text("keep_inventory", CUSTOM))
            .append(Component.text(" should be changed in the CyberSurvival config, then ", NamedTextColor.WHITE))
            .append(Component.text("/cybersurvival reload", CUSTOM))
            .append(Component.text(". Otherwise they get reset on restart.", NamedTextColor.WHITE));

    public static Component usageCyberSurvival(String label) {
        return error("Usage: /" + label + " reload");
    }

    public static Component gameRulesApplied(int worlds) {
        return PREFIX
                .append(Component.text("Gamerules applied to ", NamedTextColor.WHITE))
                .append(Component.text(worlds + (worlds == 1 ? " world" : " worlds"), CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component invalidGameRule(String name) {
        return error("Skipped invalid gamerule in config: " + name);
    }

    // Menu titles
    public static final Component BALTOP_TITLE = Component.text("Balance Top", CUSTOM);
    public static final Component RANKS_TITLE = Component.text("Ranks", CUSTOM, TextDecoration.BOLD);
    public static final Component ENDERCHEST_TITLE = Component.text("Ender Chest", CUSTOM);

    public static Component enderChestTitle(String owner) {
        return Component.text(owner + "'s Ender Chest", CUSTOM);
    }

    // Ender chest
    public static final Component ENDERCHEST_PLAYER_OFFLINE = error("That player is not online.");

    public static Component openingEnderChest(String owner) {
        return PREFIX
                .append(Component.text("Opening ", NamedTextColor.WHITE))
                .append(Component.text(owner, CUSTOM))
                .append(Component.text("'s ender chest.", NamedTextColor.WHITE));
    }

    // Menu items
    public static final Component YOUR_BALANCE_NAME = item("Your Balance", CUSTOM);
    public static final Component UNRANKED_LINE = loreValue("Position", Component.text("Unranked", CUSTOM));

    // Item names
    public static final Component AUTOSMELT_LORE = Component.text("AutoSmelt", NamedTextColor.GOLD)
            .decoration(TextDecoration.ITALIC, false);
    private Messages() {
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

    private static Component loreLine(String text) {
        return Component.text(text, NamedTextColor.WHITE).decoration(TextDecoration.ITALIC, false);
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

    // Toggle commands

    public static Component toggled(String subject, boolean enabled) {
        return PREFIX
                .append(Component.text(subject + " has been ", NamedTextColor.WHITE))
                .append(Component.text(enabled ? "enabled" : "disabled", CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component glowToggled(boolean enabled) {
        return toggled("Your glow", enabled);
    }

    public static Component bossBarToggled(boolean enabled) {
        return toggled("Your bossbar", enabled);
    }

    public static Component chatVisibilityToggled(boolean enabled) {
        return toggled("Chat visibility", enabled);
    }

    public static Component enchantApplied(String playerName) {
        return Component.text("Applied ", NamedTextColor.GREEN)
                .append(Component.text("AutoSmelt", NamedTextColor.GOLD))
                .append(Component.text(" to " + playerName + "'s pickaxe.", NamedTextColor.GREEN));
    }

    // Leaderboard menus

    public static Component topPlayerName(int position, String playerName) {
        return Component.text(playerName + " (", NamedTextColor.WHITE)
                .append(Component.text("#" + position, CUSTOM))
                .append(Component.text(")", NamedTextColor.WHITE))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component balanceLine(String balance) {
        return loreValue("Balance", Component.text("$" + balance, CUSTOM));
    }

    public static Component positionLine(int position) {
        return position > 0
                ? loreValue("Position", Component.text("#" + position, CUSTOM))
                : UNRANKED_LINE;
    }

    // Ranks menu

    public static Component rankName(TextColor color, String name) {
        return item(name, color);
    }

    public static Component rankPerk(TextColor color, String perk) {
        return Component.text("◆ ", color)
                .append(Component.text(perk, NamedTextColor.WHITE))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static List<Component> rankPerks(TextColor color, String... perks) {
        return java.util.Arrays.stream(perks).map(perk -> rankPerk(color, perk)).toList();
    }

    // /ranks give

    public static final Component USAGE_RANKS_GIVE = error("Usage: /ranks give <player> <rank>");
    public static final Component UNKNOWN_RANK = error("That rank could not be found.");
    public static final Component LUCKPERMS_UNAVAILABLE = error("LuckPerms is currently unavailable.");

    public static Component rankGroupMissing(String group) {
        return error("The LuckPerms group '" + group + "' does not exist.");
    }

    public static Component rankGiveInventoryFull(String player) {
        return error(player + " needs a free inventory slot for the Rank Note.");
    }

    public static Component rankNoteGiven(String player, Rank rank) {
        return PREFIX
                .append(Component.text("Gave ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(" a ", NamedTextColor.WHITE))
                .append(rank.displayName())
                .append(Component.text(" Rank Note.", NamedTextColor.WHITE));
    }

    public static Component rankNoteReceived(Rank rank) {
        return PREFIX
                .append(Component.text("You received a ", NamedTextColor.WHITE))
                .append(rank.displayName())
                .append(Component.text(" Rank Note! Right-click it to redeem the rank.", NamedTextColor.WHITE));
    }

    // Rank notes (right-click to get the LuckPerms rank, can be passed to other players)

    public static final Material RANK_NOTE_MATERIAL = Material.PAPER;

    public static final Component RANK_NOTE_NAME = item("Rank Note", CUSTOM).decorate(TextDecoration.BOLD);

    public static List<Component> rankNoteLore(Rank rank) {
        return List.of(
                rankNoteLine(rank),
                blankLore(),
                item("Right-click to redeem this rank.", CUSTOM)
        );
    }

    private static Component rankNoteLine(Rank rank) {
        return item("Rank: ", NamedTextColor.GRAY).append(rank.displayName());
    }

    public static final Component RANK_NOTE_ALREADY_USED = error("This Rank Note has already been used.");
    public static final Component RANK_NOTE_UNKNOWN_RANK = error("This Rank Note is for a rank that no longer exists.");
    public static final Component RANK_NOTE_ERROR = error("This Rank Note could not be redeemed. The note was not used.");
    public static final Component RANK_NOTE_MISSING = error("The Rank Note is no longer in your inventory.");
    public static final Component RANK_NOTE_NO_CRAFT = error("Rank Notes cannot be used in crafting.");

    public static Component rankAlreadyOwned(Rank rank) {
        return Component.text("You already have the ", NamedTextColor.RED)
                .append(rank.displayName())
                .append(Component.text(" rank or higher.", NamedTextColor.RED));
    }

    public static Component rankRedeemed(Rank rank) {
        return PREFIX
                .append(Component.text("You redeemed the ", NamedTextColor.WHITE))
                .append(rank.displayName())
                .append(Component.text(" rank!", NamedTextColor.WHITE));
    }

    public static final Sound SOUND_RANK_REDEEMED = Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 1F, 1.2F);
    public static final Sound SOUND_ERROR = Sound.sound(Key.key("entity.villager.no"), Sound.Source.MASTER, 1F, 1F);

    // Rank note confirm menu

    public static final Component RANK_CONFIRM_TITLE = Component.text("CONFIRM RANK", CUSTOM, TextDecoration.BOLD);
    public static final Component CONFIRM_ACCEPT = item("Confirm", NamedTextColor.GREEN).decorate(TextDecoration.BOLD);
    public static final Component CONFIRM_CANCEL = item("Cancel", NamedTextColor.RED).decorate(TextDecoration.BOLD);

    public static final List<Component> RANK_CONFIRM_LORE = List.of(
            loreLine("Click to redeem this rank."),
            loreLine("This will use up your Rank Note.")
    );

    public static final List<Component> RANK_CANCEL_LORE = List.of(loreLine("Click to keep your Rank Note."));

    public static List<Component> rankConfirmDisplayLore(Rank rank) {
        return List.of(rankNoteLine(rank));
    }
}
