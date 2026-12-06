package me.sbpro.cyberchat;

import me.sbpro.cyberchat.tags.Tag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

public final class Messages {

    public static final TextColor CUSTOM = TextColor.color(0xE056FD);

    /** Colour of the tick shown next to the selected option. */
    private static final TextColor SELECTED_TICK = TextColor.color(0x55FF55);
    private static final TextColor LOCKED = TextColor.color(0x777777);

    public static final Component PREFIX = Component.text()
            .append(Component.text("CHATCOLOR", CUSTOM, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .build();

    public static final Component PLAYER_ONLY = Component.text(
            "You must be a player to use this command.",
            NamedTextColor.RED
    );

    public static final Component NO_PERMISSION = Component.text(
            "You do not have permission to use this command.",
            NamedTextColor.RED
    );

    public static final Component NO_PERMISSION_COLOR = PREFIX
            .append(Component.text("You don't have permission to use this chat color.", NamedTextColor.RED));

    public static final Component NO_PERMISSION_BOLD = PREFIX
            .append(Component.text("You don't have permission to use bold.", NamedTextColor.RED));

    public static final Component DIALOG_TITLE = Component.text("Chat Color", NamedTextColor.WHITE);

    public static final Component NO_PERMISSION_HINT = Component.text("You don't have permission.", NamedTextColor.WHITE);

    public static final Component TOGGLE_BOLD_HINT = Component.text("Toggle bold chat", NamedTextColor.WHITE);

    public static final Component NO_PERMISSION_CUSTOM = PREFIX
            .append(Component.text("You don't have permission to use custom chat colors.", NamedTextColor.RED));

    public static final Component INVALID_HEX = PREFIX
            .append(Component.text("That isn't a valid hex color. Use the format #RRGGBB, e.g. #FF8800.", NamedTextColor.RED));

    public static final Component CUSTOM_HINT = Component.text("Pick any hex color", NamedTextColor.WHITE);

    public static final Component CUSTOM_DIALOG_TITLE = Component.text("Custom Chat Color", NamedTextColor.WHITE);

    public static final Component CUSTOM_INPUT_LABEL = Component.text("Hex color (#RRGGBB)", NamedTextColor.WHITE);

    public static final Component CUSTOM_CONFIRM = Component.text("Confirm", NamedTextColor.GREEN);

    public static final Component CUSTOM_CONFIRM_HINT = Component.text("Set this as your chat color", NamedTextColor.WHITE);

    public static final Component CUSTOM_BACK = Component.text("Back", NamedTextColor.RED);

    // Only shown when the menu was opened from /settings
    public static final Component SETTINGS_BACK = Component.text("Back", NamedTextColor.WHITE);

    public static final Component SETTINGS_BACK_HINT = Component.text("Return to Settings", NamedTextColor.WHITE);

    private Messages() {
    }

    // ==========================================
    // Tags
    // ==========================================

    /** &amp;a, &amp;l etc. and &amp;#RRGGBB in tag text. */
    private static final LegacyComponentSerializer AMPERSAND = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();

    public static final Component TAGS_PREFIX = Component.text()
            .append(Component.text("TAGS", CUSTOM, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .build();

    /**
     * [TAG] with dark gray brackets. Tag text is white unless it has its own colour codes, and
     * nothing (bold, italic, ...) carries over from the chat format or item names around it.
     */
    public static Component tagComponent(String display) {
        return Component.text()
                .color(NamedTextColor.WHITE)
                .decoration(TextDecoration.BOLD, false)
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.UNDERLINED, false)
                .decoration(TextDecoration.STRIKETHROUGH, false)
                .decoration(TextDecoration.OBFUSCATED, false)
                .append(Component.text("[", NamedTextColor.DARK_GRAY))
                .append(AMPERSAND.deserialize(display))
                .append(Component.text("]", NamedTextColor.DARK_GRAY))
                .build();
    }

    /** The tag text without colour codes, for length checks. */
    public static String plainTagText(String display) {
        return PlainTextComponentSerializer.plainText().serialize(AMPERSAND.deserialize(display));
    }

    private static Component tags(String text) {
        return TAGS_PREFIX.append(Component.text(text, NamedTextColor.WHITE));
    }

    private static Component tagsError(String text) {
        return TAGS_PREFIX.append(Component.text(text, NamedTextColor.RED));
    }

    private static Component item(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static Component tagName(Tag tag) {
        return Component.text(tag.name(), CUSTOM);
    }

    // Player messages

    public static Component tagEquipped(Tag tag) {
        return TAGS_PREFIX
                .append(Component.text("You are now using the ", NamedTextColor.WHITE))
                .append(tag.component())
                .append(Component.text(" tag.", NamedTextColor.WHITE));
    }

    public static final Component TAG_UNEQUIPPED = tags("You are no longer using a tag.");
    public static final Component TAG_LOCKED = tagsError("You don't have permission to use this tag.");
    public static final Component TAG_NO_LONGER_EXISTS = tagsError("That tag no longer exists.");

    // Admin messages

    public static final Component TAGS_USAGE = Component.text()
            .append(TAGS_PREFIX).append(Component.text("Commands:", NamedTextColor.WHITE))
            .append(Component.newline()).append(Component.text("/tags", CUSTOM))
            .append(Component.text(" - Open the tags menu", NamedTextColor.WHITE))
            .append(Component.newline()).append(Component.text("/tags create <name> <tag>", CUSTOM))
            .append(Component.text(" - Create a tag", NamedTextColor.WHITE))
            .append(Component.newline()).append(Component.text("/tags edit <name> <tag>", CUSTOM))
            .append(Component.text(" - Change a tag's text", NamedTextColor.WHITE))
            .append(Component.newline()).append(Component.text("/tags remove <name>", CUSTOM))
            .append(Component.text(" - Delete a tag", NamedTextColor.WHITE))
            .append(Component.newline()).append(Component.text("/tags list", CUSTOM))
            .append(Component.text(" - List every tag", NamedTextColor.WHITE))
            .append(Component.newline()).append(Component.text("/tags give <player> <name>", CUSTOM))
            .append(Component.text(" - Give a Tag Note", NamedTextColor.WHITE))
            .append(Component.newline()).append(Component.text("/tags reload", CUSTOM))
            .append(Component.text(" - Reload the config and tag files", NamedTextColor.WHITE))
            .build();

    public static final Component TAGS_CREATE_USAGE = tagsError("Usage: /tags create <name> <tag>");
    public static final Component TAGS_EDIT_USAGE = tagsError("Usage: /tags edit <name> <tag>");
    public static final Component TAGS_REMOVE_USAGE = tagsError("Usage: /tags remove <name>");
    public static final Component TAGS_GIVE_USAGE = tagsError("Usage: /tags give <player> <name>");

    public static final Component TAG_INVALID_NAME = tagsError(
            "Tag names can only use letters, numbers, _ and - (up to 32 characters).");

    public static Component tagTooLong(int max) {
        return tagsError("The tag can be at most " + max + " characters long (colour codes don't count).");
    }

    public static final Component TAG_EMPTY = tagsError("The tag can't be empty.");
    public static final Component TAG_SAVE_FAILED = tagsError("The tag could not be saved. Check the console.");

    public static Component tagExists(String name) {
        return tagsError("A tag called " + name + " already exists.");
    }

    public static Component unknownTag(String name) {
        return tagsError("There is no tag called " + name + ".");
    }

    public static Component tagCreated(Tag tag) {
        return TAGS_PREFIX
                .append(Component.text("Created the ", NamedTextColor.WHITE))
                .append(tagName(tag))
                .append(Component.text(" tag: ", NamedTextColor.WHITE))
                .append(tag.component())
                .append(Component.text(". Permission: ", NamedTextColor.WHITE))
                .append(Component.text(tag.permission(), CUSTOM));
    }

    public static Component tagEdited(Tag tag) {
        return TAGS_PREFIX
                .append(Component.text("The ", NamedTextColor.WHITE))
                .append(tagName(tag))
                .append(Component.text(" tag now shows as ", NamedTextColor.WHITE))
                .append(tag.component())
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component tagRemoved(Tag tag) {
        return TAGS_PREFIX
                .append(Component.text("Removed the ", NamedTextColor.WHITE))
                .append(tagName(tag))
                .append(Component.text(" tag and unequipped it from everyone.", NamedTextColor.WHITE));
    }

    public static final Component TAG_LIST_EMPTY = tags("There are no tags yet. Create one with /tags create.");

    public static Component tagListHeader(int count) {
        return tags("Tags (" + count + "):");
    }

    public static Component tagListEntry(Tag tag) {
        return Component.text(" - ", NamedTextColor.DARK_GRAY)
                .append(tagName(tag))
                .append(Component.text(" ", NamedTextColor.WHITE))
                .append(tag.component())
                .append(Component.text(" " + tag.permission(), NamedTextColor.GRAY));
    }

    public static final Component TAGS_RELOADED = tags("Reloaded the config and tags.");

    public static Component playerNotFound(String name) {
        return tagsError(name + " is not online.");
    }

    public static Component inventoryFull(String name) {
        return tagsError(name + "'s inventory is full.");
    }

    public static Component tagNoteGiven(String player, Tag tag) {
        return TAGS_PREFIX
                .append(Component.text("Gave ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(" a ", NamedTextColor.WHITE))
                .append(tag.component())
                .append(Component.text(" Tag Note.", NamedTextColor.WHITE));
    }

    public static Component tagNoteReceived(Tag tag) {
        return TAGS_PREFIX
                .append(Component.text("You received a ", NamedTextColor.WHITE))
                .append(tag.component())
                .append(Component.text(" Tag Note! Right-click it to unlock the tag.", NamedTextColor.WHITE));
    }

    // Tags menu

    public static final Component TAGS_MENU_TITLE = Component.text("TAGS", CUSTOM, TextDecoration.BOLD);

    public static Component tagItemName(Tag tag, boolean unlocked) {
        return item(tag.name(), unlocked ? CUSTOM : LOCKED).decoration(TextDecoration.BOLD, true);
    }

    public static List<Component> tagItemLore(Tag tag, String playerName, boolean unlocked, boolean equipped) {
        List<Component> lore = new ArrayList<>();
        lore.add(item("Preview: ", NamedTextColor.GRAY).append(tag.component()));
        lore.add(item(playerName + " ", NamedTextColor.WHITE)
                .append(tag.component())
                .append(Component.text(" » ", NamedTextColor.WHITE))
                .append(Component.text("Hello!", NamedTextColor.WHITE)));
        lore.add(Component.empty());
        if (!unlocked) {
            lore.add(item("Locked", NamedTextColor.RED));
        } else if (equipped) {
            lore.add(item("Equipped", SELECTED_TICK));
        } else {
            lore.add(item("Click to equip.", CUSTOM));
        }
        return lore;
    }

    public static final Component NO_TAG_NAME = item("No Tag", NamedTextColor.RED).decoration(TextDecoration.BOLD, true);

    public static List<Component> noTagLore(boolean selected) {
        return List.of(
                item("Don't show a tag in chat.", NamedTextColor.GRAY),
                Component.empty(),
                selected ? item("Equipped", SELECTED_TICK) : item("Click to remove your tag.", CUSTOM)
        );
    }

    public static final Component NO_TAGS_YET = item("No tags yet", NamedTextColor.GRAY);
    public static final Component PREVIOUS_PAGE = item("Previous Page", NamedTextColor.WHITE);
    public static final Component NEXT_PAGE = item("Next Page", NamedTextColor.WHITE);

    public static Component pageLore(int page, int pages) {
        return item("Page " + page + "/" + pages, NamedTextColor.GRAY);
    }

    // Tag notes

    public static final Material TAG_NOTE_MATERIAL = Material.PAPER;

    public static final Component TAG_NOTE_NAME = item("Tag Note", CUSTOM).decoration(TextDecoration.BOLD, true);

    private static Component tagNoteLine(Tag tag) {
        return item("Tag: ", NamedTextColor.GRAY).append(tag.component());
    }

    public static List<Component> tagNoteLore(Tag tag) {
        return List.of(
                tagNoteLine(tag),
                Component.empty(),
                item("Right-click to unlock this tag.", CUSTOM)
        );
    }

    public static final Component TAG_NOTE_ALREADY_USED = tagsError("This Tag Note has already been used.");
    public static final Component TAG_NOTE_UNKNOWN_TAG = tagsError("This Tag Note is for a tag that no longer exists.");
    public static final Component TAG_NOTE_ERROR = tagsError("This Tag Note could not be redeemed. The note was not used.");
    public static final Component TAG_NOTE_MISSING = tagsError("The Tag Note is no longer in your inventory.");
    public static final Component TAG_NOTE_NO_CRAFT = tagsError("Tag Notes cannot be used in crafting.");

    public static Component tagAlreadyOwned(Tag tag) {
        return TAGS_PREFIX
                .append(Component.text("You already have the ", NamedTextColor.RED))
                .append(tag.component())
                .append(Component.text(" tag.", NamedTextColor.RED));
    }

    public static Component tagRedeemed(Tag tag) {
        return TAGS_PREFIX
                .append(Component.text("You unlocked the ", NamedTextColor.WHITE))
                .append(tag.component())
                .append(Component.text(" tag! It is now equipped. Change it any time with ", NamedTextColor.WHITE))
                .append(Component.text("/tags", CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static final Component TAG_CONFIRM_TITLE = Component.text("CONFIRM TAG", CUSTOM, TextDecoration.BOLD);
    public static final Component CONFIRM_ACCEPT = item("Confirm", NamedTextColor.GREEN).decoration(TextDecoration.BOLD, true);
    public static final Component CONFIRM_CANCEL = item("Cancel", NamedTextColor.RED).decoration(TextDecoration.BOLD, true);

    public static final List<Component> TAG_CONFIRM_LORE = List.of(
            item("Click to unlock this tag.", NamedTextColor.WHITE),
            item("This will use up your Tag Note.", NamedTextColor.WHITE)
    );

    public static final List<Component> TAG_CANCEL_LORE = List.of(item("Click to keep your Tag Note.", NamedTextColor.WHITE));

    public static List<Component> tagConfirmDisplayLore(Tag tag) {
        return List.of(tagNoteLine(tag));
    }

    /** Dialog button label of the custom hex colour (shows the current hex in its colour when active). */
    public static Component customButton(boolean unlocked, TextColor current) {
        if (!unlocked) {
            return Component.text("Custom", LOCKED);
        }
        if (current == null) {
            return Component.text("Custom", NamedTextColor.WHITE);
        }
        return Component.text("Custom ", NamedTextColor.WHITE)
                .append(Component.text(current.asHexString().toUpperCase(), current))
                .append(Component.text(" ✓", SELECTED_TICK));
    }

    public static Component chatColorUpdated(String colorName, TextColor color) {
        return PREFIX
                .append(Component.text("Your chat color has been updated to ", NamedTextColor.WHITE))
                .append(Component.text(colorName, color))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component boldToggled(boolean enabled) {
        return PREFIX
                .append(Component.text("Bold has been ", NamedTextColor.WHITE))
                .append(Component.text(enabled ? "enabled." : "disabled.", NamedTextColor.WHITE));
    }

    public static Component selectColorHint(String colorName) {
        return Component.text("Select " + colorName, NamedTextColor.WHITE);
    }

    /** Dialog button label of a chat colour (greyed out when locked, ticked when selected). */
    public static Component colorButton(String colorName, TextColor color, boolean unlocked, boolean selected) {
        if (!unlocked) {
            return Component.text(colorName, LOCKED);
        }
        Component name = Component.text(colorName, color);
        return selected ? name.append(Component.text(" ✓", SELECTED_TICK)) : name;
    }

    /** Dialog button label of the bold toggle. */
    public static Component boldButton(boolean unlocked, boolean enabled) {
        if (!unlocked) {
            return Component.text("Bold", LOCKED);
        }
        Component name = Component.text("Bold", NamedTextColor.WHITE);
        return enabled ? name.append(Component.text(" ✓", SELECTED_TICK)) : name;
    }
}
