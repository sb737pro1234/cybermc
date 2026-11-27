package me.sbpro.cybersurvival.commands.ranks;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/**
 * A rank that can be given as a Rank Note (see Ranks.java).
 * @param id used in /ranks give and stored on notes
 * @param group LuckPerms group the player receives
 * @param prefix rank prefix in &amp; codes with &amp;#RRGGBB hex, e.g. "&amp;#6EE7B7&amp;lJ&amp;#5CDEB4&amp;le..."
 */
public record Rank(String id, String group, String prefix) {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&')
            .hexCharacter('#')
            .hexColors()
            .build();

    /** The gradient rank prefix (no italics), same as in /kits. */
    public Component displayName() {
        return LEGACY.deserialize(prefix).decoration(TextDecoration.ITALIC, false);
    }
}
