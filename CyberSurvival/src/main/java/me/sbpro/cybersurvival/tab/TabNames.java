package me.sbpro.cybersurvival.tab;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

import org.bukkit.entity.Player;

/**
 * How names look in the tab list and above heads. Hardcoded from the old TAB groups.yml:
 *
 *   Player group:  tab "&0&l[&7&lPlayer&0&l] &3" + name + LuckPerms suffix,  nametag "&2&lPlayer &3" + name + suffix
 *   Everyone else: LuckPerms prefix + name + LuckPerms suffix (tab and nametag)
 *
 * "Player group" = LuckPerms primary group called player (any case), like TAB matched it.
 */
final class TabNames {

    private static final String PLAYER_GROUP = "player";
    private static final String PLAYER_TAB_PREFIX = "&0&l[&7&lPlayer&0&l] &3";
    private static final String PLAYER_TAG_PREFIX = "&2&lPlayer &3";
    private static final String DEFAULT_PREFIX = "%prefix%";
    private static final String SUFFIX = "%suffix%";

    /** The last colour in some text: &a, &#RRGGBB, {#RRGGBB}, &x&R&R&G&G&B&B or <#RRGGBB> / <red>. */
    private static final Pattern COLOUR = Pattern.compile(
            "[&§]x(?:[&§][0-9a-fA-F]){6}|[&§]#[0-9a-fA-F]{6}|\\{#[0-9a-fA-F]{6}}|<#[0-9a-fA-F]{6}>|[&§][0-9a-fA-F]|<([a-z_]+)>");

    /** One player's name for the tab list and their nametag parts. */
    record Names(Component tabName, Component tagPrefix, Component tagSuffix, NamedTextColor tagColour) {}

    private TabNames() {}

    static Names of(Player player) {
        boolean playerGroup = PLAYER_GROUP.equalsIgnoreCase(TabText.primaryGroup(player));
        String tabPrefix = playerGroup ? PLAYER_TAB_PREFIX : DEFAULT_PREFIX;
        String tagPrefix = playerGroup ? PLAYER_TAG_PREFIX : DEFAULT_PREFIX;

        return new Names(
                TabText.render(player, tabPrefix + "%player%" + SUFFIX),
                TabText.render(player, tagPrefix),
                TabText.render(player, SUFFIX),
                lastColour(TabText.plain(player, tagPrefix))
        );
    }

    /** The colour the name above the head takes (white when the prefix has none). */
    private static NamedTextColor lastColour(String text) {
        NamedTextColor found = NamedTextColor.WHITE;
        Matcher matcher = COLOUR.matcher(text);
        while (matcher.find()) {
            NamedTextColor colour = colour(matcher.group(), matcher.group(1));
            if (colour != null) found = colour;
        }
        return found;
    }

    private static NamedTextColor colour(String match, String tagName) {
        if (tagName != null) return NamedTextColor.NAMES.value(tagName);
        String hex = match.replaceAll("[^0-9a-fA-F]", "");
        if (match.length() == 2) {
            return switch (Character.toLowerCase(match.charAt(1))) {
                case '0' -> NamedTextColor.BLACK;
                case '1' -> NamedTextColor.DARK_BLUE;
                case '2' -> NamedTextColor.DARK_GREEN;
                case '3' -> NamedTextColor.DARK_AQUA;
                case '4' -> NamedTextColor.DARK_RED;
                case '5' -> NamedTextColor.DARK_PURPLE;
                case '6' -> NamedTextColor.GOLD;
                case '7' -> NamedTextColor.GRAY;
                case '8' -> NamedTextColor.DARK_GRAY;
                case '9' -> NamedTextColor.BLUE;
                case 'a' -> NamedTextColor.GREEN;
                case 'b' -> NamedTextColor.AQUA;
                case 'c' -> NamedTextColor.RED;
                case 'd' -> NamedTextColor.LIGHT_PURPLE;
                case 'e' -> NamedTextColor.YELLOW;
                default -> NamedTextColor.WHITE;
            };
        }
        // Nametags only have the 16 colours, so hex uses the closest one
        TextColor colour = TextColor.fromHexString("#" + hex.substring(hex.length() - 6));
        return colour == null ? null : NamedTextColor.nearestTo(colour);
    }
}
