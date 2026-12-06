package me.sbpro.cyberchat.tags;

import me.sbpro.cyberchat.Messages;
import net.kyori.adventure.text.Component;

/**
 * A chat tag. {@code id} is the lowercase name used in commands and the permission,
 * {@code name} is the name as staff typed it (menu item name) and {@code display} is the
 * shown text with &amp; colour codes, e.g. "&amp;aSURVIVAL".
 */
public record Tag(String id, String name, String display) {

    public static final String PERMISSION_PREFIX = "cyber.tags.";

    public String permission() {
        return PERMISSION_PREFIX + id;
    }

    /** The tag with its dark gray brackets, e.g. [SURVIVAL]. */
    public Component component() {
        return Messages.tagComponent(display);
    }
}
