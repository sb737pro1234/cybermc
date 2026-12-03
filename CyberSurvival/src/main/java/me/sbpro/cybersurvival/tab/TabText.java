package me.sbpro.cybersurvival.tab;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.model.user.User;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Turns tab.yml text into components: placeholders first, then colours.
 *
 * Colours accepted (the same formats TAB reads, so LuckPerms prefixes written for TAB keep working):
 * &a / §a codes, &#RRGGBB, {#RRGGBB}, &x&R&R&G&G&B&B, <#RRGGBB>, MiniMessage tags,
 * and TAB gradients <#RRGGBB>text</#RRGGBB> and {#RRGGBB>}text{#RRGGBB<}.
 *
 * Placeholder values are escaped (so an alliance called "<red>" shows as text), except LuckPerms ones
 * (%prefix%, %suffix%, %luckperms_...%), which are set by staff and may contain colours or MiniMessage.
 */
final class TabText {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private static final Pattern PLACEHOLDER = Pattern.compile("%([^%\\s]+)%");
    private static final Pattern TAB_GRADIENT = Pattern.compile("<#([0-9a-fA-F]{6})>(.*?)</#([0-9a-fA-F]{6})>");
    private static final Pattern BRACE_GRADIENT = Pattern.compile("\\{#([0-9a-fA-F]{6})>}(.*?)\\{#([0-9a-fA-F]{6})<}");
    private static final Pattern BRACE_HEX = Pattern.compile("\\{#([0-9a-fA-F]{6})}");
    private static final Pattern AMP_HEX = Pattern.compile("[&§]#([0-9a-fA-F]{6})");
    private static final Pattern SPIGOT_HEX = Pattern.compile(
            "[&§]x[&§]([0-9a-fA-F])[&§]([0-9a-fA-F])[&§]([0-9a-fA-F])[&§]([0-9a-fA-F])[&§]([0-9a-fA-F])[&§]([0-9a-fA-F])");
    private static final Pattern LEGACY = Pattern.compile("[&§]([0-9a-fk-orA-FK-OR])");

    private static final Map<Character, String> LEGACY_TAGS = Map.ofEntries(
            Map.entry('0', "black"), Map.entry('1', "dark_blue"), Map.entry('2', "dark_green"),
            Map.entry('3', "dark_aqua"), Map.entry('4', "dark_red"), Map.entry('5', "dark_purple"),
            Map.entry('6', "gold"), Map.entry('7', "gray"), Map.entry('8', "dark_gray"),
            Map.entry('9', "blue"), Map.entry('a', "green"), Map.entry('b', "aqua"),
            Map.entry('c', "red"), Map.entry('d', "light_purple"), Map.entry('e', "yellow"),
            Map.entry('f', "white"), Map.entry('k', "obfuscated"), Map.entry('l', "bold"),
            Map.entry('m', "strikethrough"), Map.entry('n', "underlined"), Map.entry('o', "italic"),
            Map.entry('r', "reset")
    );

    private TabText() {}

    /** Fills in placeholders for {@code player} and parses the colours. */
    static Component render(Player player, String text) {
        if (text == null || text.isEmpty()) return Component.empty();
        return MINI.deserialize(toMiniMessage(placeholders(player, text)));
    }

    /** Fills in placeholders only (for sort-by). */
    static String plain(Player player, String text) {
        if (text == null || text.isEmpty()) return "";
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String value = value(player, matcher.group(1), matcher.group());
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String placeholders(Player player, String text) {
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1).toLowerCase(Locale.ROOT);
            String value = value(player, name, matcher.group());
            boolean trusted = name.equals("prefix") || name.equals("suffix") || name.startsWith("luckperms");
            matcher.appendReplacement(out, Matcher.quoteReplacement(trusted ? value : MINI.escapeTags(value)));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String value(Player player, String name, String raw) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "player" -> player.getName();
            case "ping" -> String.valueOf(player.getPing());
            case "prefix" -> luckPermsMeta(player, true);
            case "suffix" -> luckPermsMeta(player, false);
            default -> {
                if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) yield raw;
                yield PlaceholderAPI.setPlaceholders(player, raw);
            }
        };
    }

    /** The player's LuckPerms primary group, or "" without LuckPerms. */
    static String primaryGroup(Player player) {
        User user = luckPermsUser(player);
        return user == null ? "" : user.getPrimaryGroup();
    }

    private static User luckPermsUser(Player player) {
        if (!Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) return null;
        RegisteredServiceProvider<LuckPerms> provider = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (provider == null) return null;
        return provider.getProvider().getUserManager().getUser(player.getUniqueId());
    }

    /** The prefix/suffix straight from LuckPerms' cached meta (always current after a rank change). */
    private static String luckPermsMeta(Player player, boolean prefix) {
        User user = luckPermsUser(player);
        if (user == null) return "";
        CachedMetaData meta = user.getCachedData().getMetaData();
        String value = prefix ? meta.getPrefix() : meta.getSuffix();
        return value == null ? "" : value;
    }

    /** Every colour format above -> MiniMessage tags. Colour codes reset formatting, like they do in vanilla. */
    private static String toMiniMessage(String text) {
        text = TAB_GRADIENT.matcher(text).replaceAll("<gradient:#$1:#$3>$2</gradient>");
        text = BRACE_GRADIENT.matcher(text).replaceAll("<gradient:#$1:#$3>$2</gradient>");
        text = SPIGOT_HEX.matcher(text).replaceAll("<reset><#$1$2$3$4$5$6>");
        text = AMP_HEX.matcher(text).replaceAll("<reset><#$1>");
        text = BRACE_HEX.matcher(text).replaceAll("<reset><#$1>");

        Matcher matcher = LEGACY.matcher(text);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            char code = Character.toLowerCase(matcher.group(1).charAt(0));
            String tag = LEGACY_TAGS.get(code);
            boolean colour = (code >= '0' && code <= '9') || (code >= 'a' && code <= 'f');
            matcher.appendReplacement(out, Matcher.quoteReplacement(colour ? "<reset><" + tag + ">" : "<" + tag + ">"));
        }
        matcher.appendTail(out);
        return out.toString();
    }
}
