package me.sbpro.cyberprofiles;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

public final class Messages {

    public static final TextColor CUSTOM = TextColor.color(0xFF5F1F);

    public static final Component PREFIX = Component.text()
            .append(Component.text("Cyber", CUSTOM, TextDecoration.BOLD))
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

    public static final Component PLAYER_NOT_ONLINE = PREFIX
            .append(Component.text("That player is not online.", NamedTextColor.RED));

    public static final Component BACK_BUTTON = Component.text("Back", CUSTOM);
    public static final Component BACK_BUTTON_HINT = Component.text("Return to Statistics", NamedTextColor.WHITE);
    public static final Component BACK_TO_PROFILE_HINT = Component.text("Return to Profile", NamedTextColor.WHITE);
    public static final Component CLOSE_BUTTON = Component.text("Close", CUSTOM);
    public static final Component CLOSE_BUTTON_HINT = Component.text("Close statistics", NamedTextColor.WHITE);

    public static final Component SUMMARY_NAME = Component.text("Player Summary", CUSTOM);

    public static final Component UNKNOWN = Component.text("Unknown", NamedTextColor.WHITE);

    private Messages() {
    }

    /** Title of the main statistics inventory. */
    public static Component statisticsTitle(boolean ownStatistics, String targetName) {
        if (ownStatistics) {
            return Component.text("Statistics", CUSTOM, TextDecoration.BOLD);
        }
        return Component.text("Statistics for ", NamedTextColor.WHITE, TextDecoration.BOLD)
                .append(Component.text(targetName, CUSTOM, TextDecoration.BOLD));
    }

    /** Title of a category inventory. */
    public static Component categoryTitle(String category, boolean ownStatistics, String targetName) {
        Component title = Component.text(category, CUSTOM);
        if (ownStatistics) {
            return title;
        }
        return title
                .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                .append(Component.text(targetName, NamedTextColor.WHITE));
    }

    /** Display name of a category button. */
    public static Component categoryButton(String title) {
        return Component.text(title, CUSTOM);
    }

    /** Description line on a category button. */
    public static Component categoryButtonHint(String description) {
        return Component.text(description, NamedTextColor.WHITE);
    }

    /** Display name of a single statistic item. */
    public static Component statName(String label) {
        return Component.text(label, CUSTOM);
    }

    /** The value line of a single statistic item. */
    public static Component statValue(String value) {
        return Component.text(value, NamedTextColor.WHITE);
    }

    /** A single "Label: value" line in the player summary. */
    public static Component summaryLine(String label, Component value) {
        return Component.text(label + ": ", NamedTextColor.WHITE).append(value);
    }

    public static Component summaryValue(String value) {
        return Component.text(value, CUSTOM);
    }

    // ------------------------------------------------------------------
    // Friends
    // ------------------------------------------------------------------

    public static final Component FRIENDS_PREFIX = Component.text()
            .append(Component.text("FRIENDS", CUSTOM, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .build();

    public static final Component FRIENDS_USAGE = FRIENDS_PREFIX
            .append(Component.text("Usage: /friends [add|accept|deny|remove|view] <PLAYER> or /friends [list|requests|settings]", NamedTextColor.RED));

    public static final Component FRIENDS_PLAYER_NOT_ONLINE = FRIENDS_PREFIX
            .append(Component.text("That player is not online.", NamedTextColor.RED));

    public static final Component FRIENDS_CANNOT_ADD_SELF = FRIENDS_PREFIX
            .append(Component.text("You cannot friend yourself.", NamedTextColor.RED));

    public static final Component FRIENDS_LIST_EMPTY = FRIENDS_PREFIX
            .append(Component.text("You have no friends yet. Use ", NamedTextColor.WHITE))
            .append(Component.text("/friends add <PLAYER>", CUSTOM))
            .append(Component.text(".", NamedTextColor.WHITE));

    private static Component friendsMessage(String before, String name, String after) {
        return FRIENDS_PREFIX
                .append(Component.text(before, NamedTextColor.WHITE))
                .append(Component.text(name, CUSTOM))
                .append(Component.text(after, NamedTextColor.WHITE));
    }

    private static Component friendsError(String before, String name, String after) {
        return FRIENDS_PREFIX
                .append(Component.text(before, NamedTextColor.RED))
                .append(Component.text(name, CUSTOM))
                .append(Component.text(after, NamedTextColor.RED));
    }

    // Friend notifications (sent to online friends with Friend Notifications on)

    public static Component friendJoined(String name) {
        return friendsMessage("Friend ", name, " joined.");
    }

    public static Component friendLeft(String name) {
        return friendsMessage("Friend ", name, " left.");
    }

    public static Component friendDied(String name) {
        return friendsMessage("Friend ", name, " died.");
    }

    public static Component friendsRequestSent(String name) {
        return friendsMessage("Friend request sent to ", name, ".");
    }

    /** Request notice with clickable [Accept] / [Deny] buttons. */
    public static Component friendsRequestReceived(String name) {
        return friendsMessage("", name, " wants to be your friend. ")
                .append(Component.text("[Accept]", NamedTextColor.GREEN, TextDecoration.BOLD)
                        .clickEvent(ClickEvent.runCommand("/friends accept " + name))
                        .hoverEvent(HoverEvent.showText(Component.text("Accept " + name, NamedTextColor.GREEN))))
                .append(Component.text(" "))
                .append(Component.text("[Deny]", NamedTextColor.RED, TextDecoration.BOLD)
                        .clickEvent(ClickEvent.runCommand("/friends deny " + name))
                        .hoverEvent(HoverEvent.showText(Component.text("Deny " + name, NamedTextColor.RED))));
    }

    public static Component friendsRequestAlreadySent(String name) {
        return friendsError("You already sent a request to ", name, ".");
    }

    public static Component friendsAlreadyFriends(String name) {
        return friendsError("You are already friends with ", name, ".");
    }

    public static Component friendsNoRequest(String name) {
        return friendsError("You have no friend request from ", name, ".");
    }

    public static Component friendsNotFriends(String name) {
        return friendsError("You are not friends with ", name, ".");
    }

    public static Component friendsNowFriends(String name) {
        return friendsMessage("You are now friends with ", name, "!");
    }

    public static Component friendsRequestDenied(String name) {
        return friendsMessage("Denied the friend request from ", name, ".");
    }

    public static Component friendsRequestDeniedBy(String name) {
        return friendsMessage("", name, " denied your friend request.");
    }

    public static Component friendsRemoved(String name) {
        return friendsMessage("Removed ", name, " from your friends.");
    }

    public static Component friendsRemovedBy(String name) {
        return friendsMessage("", name, " removed you from their friends.");
    }

    public static final Component FRIENDS_NOBODY_TO_ADD = FRIENDS_PREFIX
            .append(Component.text("There is nobody online to add.", NamedTextColor.RED));

    public static final Component FRIENDS_NO_REQUESTS = FRIENDS_PREFIX
            .append(Component.text("You have no friend requests.", NamedTextColor.RED));

    // ---------------------------------------------------- Friends dialogs

    public static final Component FRIENDS_DIALOG_TITLE = Component.text("Friends", CUSTOM, TextDecoration.BOLD);
    public static final Component FRIENDS_REMOVE_TITLE = Component.text("Remove Friend", NamedTextColor.RED, TextDecoration.BOLD);

    public static final Component FRIENDS_DIALOG_CLOSE = Component.text("Close", NamedTextColor.WHITE);
    public static final Component FRIENDS_DIALOG_BACK = Component.text("Back", NamedTextColor.WHITE);
    public static final Component FRIENDS_CONFIRM_REMOVE = Component.text("Remove", NamedTextColor.RED);
    public static final Component FRIENDS_CANCEL = Component.text("Cancel", NamedTextColor.WHITE);
    public static final Component FRIENDS_ACCEPT = Component.text("Accept", NamedTextColor.GREEN);
    public static final Component FRIENDS_DENY = Component.text("Deny", NamedTextColor.RED);

    public static Component friendsDialogButton(String label) {
        return Component.text(label, CUSTOM);
    }

    public static Component friendsDialogButtonDanger(String label) {
        return Component.text(label, NamedTextColor.RED);
    }

    public static Component friendsDialogButtonOffline(String label) {
        return Component.text(label + " (Offline)", NamedTextColor.GRAY);
    }

    public static Component friendsDialogTooltip(String text) {
        return Component.text(text, NamedTextColor.WHITE);
    }

    public static Component friendsRequestsButton(int requests) {
        if (requests == 0) {
            return Component.text("Requests", CUSTOM);
        }
        return Component.text("Requests (", CUSTOM)
                .append(Component.text(requests, NamedTextColor.GREEN))
                .append(Component.text(")", CUSTOM));
    }

    public static Component friendsDialogBody(int friends, int online, int requests) {
        return Component.text("Friends: ", NamedTextColor.WHITE)
                .append(Component.text(friends, CUSTOM))
                .append(Component.text(" (", NamedTextColor.WHITE))
                .append(Component.text(online + " online", NamedTextColor.GREEN))
                .append(Component.text(")", NamedTextColor.WHITE))
                .append(Component.newline())
                .append(Component.text("Friend requests: ", NamedTextColor.WHITE))
                .append(Component.text(requests, CUSTOM));
    }

    public static Component friendsPlayerTitle(String name) {
        return Component.text(name, CUSTOM, TextDecoration.BOLD);
    }

    public static Component friendDialogBody(boolean online) {
        return Component.text("Your friend is ", NamedTextColor.WHITE)
                .append(Component.text(online ? "online" : "offline",
                        online ? NamedTextColor.GREEN : NamedTextColor.GRAY))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component friendsRemoveBody(String name) {
        return Component.text("Remove ", NamedTextColor.WHITE)
                .append(Component.text(name, CUSTOM))
                .append(Component.text(" from your friends?", NamedTextColor.WHITE));
    }

    public static Component friendsRequestBody(String name) {
        return Component.text(name, CUSTOM)
                .append(Component.text(" wants to be your friend.", NamedTextColor.WHITE));
    }

    // ---------------------------------------------------- Friends head menus

    public static final Component FRIENDS_BACK = Component.text("Back", CUSTOM);
    public static final Component FRIENDS_PREVIOUS_PAGE = Component.text("Previous Page", CUSTOM);
    public static final Component FRIENDS_NEXT_PAGE = Component.text("Next Page", CUSTOM);

    public static final Component FRIENDS_CLICK_FOR_OPTIONS = Component.text("Click for options", NamedTextColor.YELLOW);
    public static final Component FRIENDS_CLICK_TO_SEND = Component.text("Click to send a friend request", NamedTextColor.YELLOW);
    public static final Component FRIENDS_CLICK_TO_ACCEPT = Component.text("Click to accept", NamedTextColor.YELLOW);
    public static final Component FRIENDS_CLICK_TO_ANSWER = Component.text("Click to accept or deny", NamedTextColor.YELLOW);
    public static final Component FRIENDS_LORE_REQUEST_SENT = Component.text("Request sent", NamedTextColor.GRAY);
    public static final Component FRIENDS_LORE_WANTS_YOU = Component.text("Wants to be your friend", NamedTextColor.GREEN);

    /** Inventory title for a head list ("FRIENDS", "ADD" or "REQUESTS"). */
    public static Component friendsListTitle(String mode, int page) {
        String title = switch (mode) {
            case "ADD" -> "Add Friend";
            case "REQUESTS" -> "Friend Requests";
            default -> "Friends";
        };
        Component component = Component.text(title, CUSTOM, TextDecoration.BOLD);
        if (page > 1) {
            component = component.append(Component.text(" (" + page + ")", NamedTextColor.DARK_GRAY));
        }
        return component;
    }

    public static final Component FRIENDS_CLICK_FOR_PROFILE = Component.text("Click to view profile", NamedTextColor.YELLOW);
    public static final Component FRIENDS_LORE_YOUR_FRIEND = Component.text("Your friend", NamedTextColor.GREEN);
    public static final Component FRIENDS_LORE_THIS_IS_YOU = Component.text("This is you", NamedTextColor.GRAY);

    public static final Component FRIENDS_PLAYER_NEVER_JOINED = FRIENDS_PREFIX
            .append(Component.text("That player has never joined.", NamedTextColor.RED));

    public static Component friendsViewEmpty(String name) {
        return friendsError("", name, " has no friends yet.");
    }

    public static Component friendsViewTitle(String owner, int page) {
        Component component = Component.text(owner + "'s Friends", CUSTOM, TextDecoration.BOLD);
        if (page > 1) {
            component = component.append(Component.text(" (" + page + ")", NamedTextColor.DARK_GRAY));
        }
        return component;
    }

    public static Component friendsHeadName(String name) {
        return Component.text(name, CUSTOM);
    }

    public static Component friendsStatusLine(boolean online) {
        return online
                ? Component.text("Online", NamedTextColor.GREEN)
                : Component.text("Offline", NamedTextColor.GRAY);
    }

    // ---------------------------------------------------- Friend settings

    public static final Component FRIENDS_SETTINGS_TITLE = Component.text("Friend Settings", CUSTOM, TextDecoration.BOLD);
    public static final Component FRIENDS_SETTINGS_BODY = Component.text("Click a setting to toggle it.", NamedTextColor.WHITE);
    public static final Component FRIENDS_LORE_NOT_ACCEPTING = Component.text("Not accepting friend requests", NamedTextColor.RED);

    public static final Component FRIENDLY_FIRE_OFF_YOURS =
            Component.text("You have friendly fire turned off.", NamedTextColor.RED);

    public static Component friendlyFireOffFor(String name) {
        return Component.text(name, CUSTOM)
                .append(Component.text(" has friendly fire turned off.", NamedTextColor.RED));
    }

    public static Component friendsRequestsDisabled(String name) {
        return friendsError("", name, " is not accepting friend requests.");
    }

    /** "Label: Enabled/Disabled" button text (also used by CyberSurvival /settings). */
    public static Component friendSettingButton(String label, boolean enabled) {
        return Component.text(label + ": ", CUSTOM).append(friendSettingState(enabled));
    }

    public static Component friendSettingState(boolean enabled) {
        return enabled
                ? Component.text("Enabled", NamedTextColor.GREEN)
                : Component.text("Disabled", NamedTextColor.RED);
    }

    public static Component friendSettingToggled(String label, boolean enabled) {
        return FRIENDS_PREFIX
                .append(Component.text(label + " ", CUSTOM))
                .append(enabled
                        ? Component.text("enabled", NamedTextColor.GREEN)
                        : Component.text("disabled", NamedTextColor.RED))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    // ------------------------------------------------------------------
    // Profile
    // ------------------------------------------------------------------

    public static final Component PROFILE_PLAYER_NEVER_JOINED = PREFIX
            .append(Component.text("That player has never joined.", NamedTextColor.RED));

    public static final Component PROFILE_STATS_OFFLINE = PREFIX
            .append(Component.text("Statistics can only be viewed while that player is online.", NamedTextColor.RED));

    public static final Component PROFILE_STATS_BUTTON = Component.text("Statistics", CUSTOM);
    public static final Component PROFILE_STATS_BUTTON_OFFLINE = Component.text("Statistics (Offline)", NamedTextColor.GRAY);
    public static final Component PROFILE_STATS_OFFLINE_HINT = Component.text("Only available while they're online", NamedTextColor.GRAY);
    public static final Component PROFILE_FRIENDS_BUTTON = Component.text("Friends", CUSTOM);

    public static Component profileTitle(boolean own, String name) {
        if (own) {
            return Component.text("Profile", CUSTOM, TextDecoration.BOLD);
        }
        return Component.text(name + "'s Profile", CUSTOM, TextDecoration.BOLD);
    }

    public static Component profileHeadName(String name) {
        return Component.text(name, CUSTOM, TextDecoration.BOLD);
    }

    public static Component profileStatsHint(boolean own, String name) {
        return Component.text(own ? "View your statistics" : "View " + name + "'s statistics", NamedTextColor.WHITE);
    }

    public static Component profileFriendsHint(boolean own, String name, int friends) {
        return Component.text(own ? "View your friends (" : "View " + name + "'s friends (", NamedTextColor.WHITE)
                .append(Component.text(friends, CUSTOM))
                .append(Component.text(")", NamedTextColor.WHITE));
    }

    /** A single "Label: value" line on the profile head. */
    public static Component profileLine(String label, Component value) {
        return Component.text(label + ": ", NamedTextColor.WHITE).append(value);
    }

    public static Component profileValue(String value) {
        return Component.text(value, CUSTOM);
    }

    public static Component profileStatus(boolean online) {
        return online
                ? Component.text("Online", NamedTextColor.GREEN)
                : Component.text("Offline", NamedTextColor.GRAY);
    }
}
