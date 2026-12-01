package me.sbpro.cybersurvival.settings;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/** Text of the /settings dialogs. */
final class SettingsMessages {

    public static final Component SETTINGS_BACK = Component.text("Back", NamedTextColor.WHITE);
    public static final Component SETTINGS_BOSSBAR = Component.text("Bossbar: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_GENERAL = Component.text("General", TextColor.color(0x00AAFF));
    public static final Component SETTINGS_GENERAL_SETTINGS = Component.text("Chat, trade and other general settings", NamedTextColor.WHITE);
    public static final Component SETTINGS_CHAT_VISIBILITY = Component.text("Chat Visibility: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_CLOSE = Component.text("Close", NamedTextColor.WHITE);
    public static final Component SETTINGS_CLOSE_THE_SETTINGS_MENU = Component.text("Close the settings menu", NamedTextColor.WHITE);
    public static final Component SETTINGS_CRAFTING_TABLE = Component.text("Crafting Table", NamedTextColor.WHITE);
    public static final Component SETTINGS_ENDER_CHEST = Component.text("Ender Chest", NamedTextColor.WHITE);
    public static final Component SETTINGS_CHAT_COLOR = Component.text("Chat Color", NamedTextColor.WHITE);
    public static final Component SETTINGS_CHAT_COLOR_DESCRIPTION = Component.text("Change your chat color", NamedTextColor.WHITE);
    public static final Component SETTINGS_GLOW =Component.text("Glow: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_MISC = Component.text("Misc", TextColor.color(0x55FF55));
    public static final Component SETTINGS_MISCELLANEOUS_OPTIONS = Component.text("Miscellaneous options", NamedTextColor.WHITE);
    public static final Component SETTINGS_NIGHT_VISION = Component.text("Night Vision: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_OPEN_THE_CRAFTING_TABLE = Component.text("Open the crafting table", NamedTextColor.WHITE);
    public static final Component SETTINGS_OPEN_YOUR_ENDER_CHEST = Component.text("Open your Ender Chest", NamedTextColor.WHITE);
    // CyberProfiles' Messages.CUSTOM (copied, not referenced: CyberProfiles is optional)
    public static final Component SETTINGS_FRIENDS = Component.text("Friends", TextColor.color(0xFF5F1F));
    public static final Component SETTINGS_FRIENDS_DESCRIPTION = Component.text("Friend requests, notifications and friendly fire", NamedTextColor.WHITE);
    public static final Component SETTINGS_TELEPORT = Component.text("Teleport", TextColor.color(0xAA77FF));
    public static final Component SETTINGS_TELEPORT_REQUEST_SETTINGS = Component.text("Teleport request settings", NamedTextColor.WHITE);
    public static final Component SETTINGS_RETURN_TO_SETTINGS = Component.text("Return to Settings", NamedTextColor.WHITE);
    public static final Component SETTINGS_SCOREBOARD = Component.text("Scoreboard: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_SETTINGS = Component.text("Settings", NamedTextColor.WHITE);
    public static final Component SETTINGS_JOIN_TITLE = Component.text("Join Title: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_TOGGLE_YOUR_JOIN_TITLE = Component.text("Toggle the welcome title shown when you join", NamedTextColor.WHITE);
    public static final Component SETTINGS_TOGGLE_YOUR_BOSSBAR =Component.text("Toggle your bossbar", NamedTextColor.WHITE);
    public static final Component SETTINGS_TOGGLE_YOUR_CHAT_VISIBILITY = Component.text("Toggle your chat visibility", NamedTextColor.WHITE);
    public static final Component SETTINGS_TRADE_REQUESTS = Component.text("Trade Requests: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_TRADE_REQUESTS_DESCRIPTION =
            Component.text("Control whether players can send you /trade requests", NamedTextColor.WHITE);
    public static final Component SETTINGS_CLEAR_MESSAGES = Component.text("Entity Clear Messages: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_CLEAR_MESSAGES_DESCRIPTION =
            Component.text("Chat warnings before entities are cleared", NamedTextColor.WHITE);
    public static final Component SETTINGS_CLEAR_ACTION_BAR = Component.text("Entity Clear Action Bar: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_CLEAR_ACTION_BAR_DESCRIPTION =
            Component.text("Action bar countdown before entities are cleared", NamedTextColor.WHITE);
    public static final Component SETTINGS_REBOOT_MESSAGES = Component.text("Reboot Messages: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_REBOOT_MESSAGES_DESCRIPTION =
            Component.text("Chat warnings before the server reboots", NamedTextColor.WHITE);
    public static final Component SETTINGS_TOGGLE_YOUR_NIGHT_VISION = Component.text("Toggle your night vision", NamedTextColor.WHITE);
    public static final Component SETTINGS_TOGGLE_YOUR_PLAYER_GLOW = Component.text("Toggle your player glow", NamedTextColor.WHITE);
    public static final Component SETTINGS_TOGGLE_YOUR_SCOREBOARD = Component.text("Toggle your scoreboard", NamedTextColor.WHITE);
    public static final Component SETTINGS_VISUALS = Component.text("Visuals", TextColor.color(0xFF77CC));
    public static final Component SETTINGS_VISUAL_AND_DISPLAY_SETTINGS = Component.text("Visual and display settings", NamedTextColor.WHITE);
    public static final Component SETTINGS_TPA = Component.text("TPA: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_TPA_DESCRIPTION =
            Component.text("Control whether players can request that you teleport to them", NamedTextColor.WHITE);
    public static final Component SETTINGS_TPAHERE = Component.text("TPAHere: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_TPAHERE_DESCRIPTION =
            Component.text("Control whether players can request to teleport to you", NamedTextColor.WHITE);
    public static final Component SETTINGS_TPAUTO = Component.text("TPAuto: ", NamedTextColor.WHITE);
    public static final Component SETTINGS_TPAUTO_DESCRIPTION =
            Component.text("Automatically accept requests to teleport to you", NamedTextColor.WHITE);

    private SettingsMessages() {
    }
}
