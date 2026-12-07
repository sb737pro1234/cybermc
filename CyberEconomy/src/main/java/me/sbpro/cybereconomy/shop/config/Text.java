package me.sbpro.cybereconomy.shop.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

/**
 * Turns config text into components. Both & codes (&a, &l, &#3B82F6) and MiniMessage tags work,
 * \n (typed or real) starts a new lore line and '' in a lore list is a blank line.
 */
public final class Text {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private Text() {}

    /** One line of config text, not italic unless the text says so. */
    public static Component parse(String raw) {
        if (raw == null || raw.isEmpty()) return Component.empty();
        return MINI_MESSAGE.deserialize(legacyToMini(raw))
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /**
     * Lore lines from a list of config strings. \n splits a string into more lines, and '' is a blank line.
     * A list with nothing but '' (like {@code undefined: ['']}) means "no lore" and adds nothing.
     */
    public static List<Component> lines(List<String> raw, Map<String, String> placeholders) {
        List<Component> lines = new ArrayList<>();
        if (raw == null || raw.stream().allMatch(entry -> entry == null || entry.isEmpty())) return lines;

        for (String entry : raw) {
            if (entry == null || entry.isEmpty()) {
                lines.add(Component.empty());
                continue;
            }

            String replaced = replace(entry, placeholders).replace("\\n", "\n");
            for (String line : replaced.split("\n", -1)) {
                lines.add(parse(line));
            }
        }
        return lines;
    }

    public static String replace(String raw, Map<String, String> placeholders) {
        if (raw == null || placeholders == null || placeholders.isEmpty() || raw.indexOf('%') < 0) return raw;

        String result = raw;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        return result;
    }

    /** Swaps & codes for MiniMessage tags. A colour code resets formatting, like it does in vanilla. */
    private static String legacyToMini(String raw) {
        if (raw.indexOf('&') < 0 && raw.indexOf('§') < 0) return raw;

        StringBuilder out = new StringBuilder(raw.length() + 16);
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if ((c != '&' && c != '§') || i + 1 >= raw.length()) {
                out.append(c);
                continue;
            }

            char code = Character.toLowerCase(raw.charAt(i + 1));

            // &#RRGGBB
            if (code == '#' && i + 8 <= raw.length() && isHex(raw, i + 2, i + 8)) {
                out.append("<reset><#").append(raw, i + 2, i + 8).append('>');
                i += 7;
                continue;
            }

            String tag = switch (code) {
                case '0' -> "<reset><black>";
                case '1' -> "<reset><dark_blue>";
                case '2' -> "<reset><dark_green>";
                case '3' -> "<reset><dark_aqua>";
                case '4' -> "<reset><dark_red>";
                case '5' -> "<reset><dark_purple>";
                case '6' -> "<reset><gold>";
                case '7' -> "<reset><gray>";
                case '8' -> "<reset><dark_gray>";
                case '9' -> "<reset><blue>";
                case 'a' -> "<reset><green>";
                case 'b' -> "<reset><aqua>";
                case 'c' -> "<reset><red>";
                case 'd' -> "<reset><light_purple>";
                case 'e' -> "<reset><yellow>";
                case 'f' -> "<reset><white>";
                case 'k' -> "<obfuscated>";
                case 'l' -> "<bold>";
                case 'm' -> "<strikethrough>";
                case 'n' -> "<underlined>";
                case 'o' -> "<italic>";
                case 'r' -> "<reset>";
                default -> null;
            };

            if (tag == null) {
                out.append(c);
                continue;
            }

            out.append(tag);
            i++;
        }
        return out.toString();
    }

    private static boolean isHex(String text, int from, int to) {
        for (int i = from; i < to; i++) {
            if (Character.digit(text.charAt(i), 16) < 0) return false;
        }
        return true;
    }
}
