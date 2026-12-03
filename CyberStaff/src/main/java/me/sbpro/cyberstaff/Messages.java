package me.sbpro.cyberstaff;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import me.sbpro.cyberstaff.punishment.OffenceRecord;
import me.sbpro.cyberstaff.punishment.Punishment;
import me.sbpro.cyberstaff.punishment.PunishmentTier;
import me.sbpro.cyberstaff.sus.SusNote;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class Messages {

    /** Cyber network colour (used on ban/mute screens and offence headers). */
    public static final TextColor BRAND = TextColor.color(0x00AAFF);

    public static final TextColor CUSTOM = TextColor.color(0x2979FF);

    public static final Component PREFIX = Component.text()
            .append(Component.text("STAFF", CUSTOM, TextDecoration.BOLD))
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

    public static final Component COMMAND_NOT_AVAILABLE = PREFIX
            .append(Component.text("This command is not available. Please use /offend", NamedTextColor.WHITE));

    public static final Component CHAT_LOCKED = PREFIX
            .append(Component.text("Chat is now locked.", NamedTextColor.RED));

    public static final Component CHAT_UNLOCKED = PREFIX
            .append(Component.text("Chat has been unlocked. You may type as normal.", NamedTextColor.GREEN));

    public static final Component CHAT_CURRENTLY_LOCKED = PREFIX
            .append(Component.text("The chat is currently locked. Please wait......", NamedTextColor.RED));

    public static final Component MESSAGE = Component.empty();

    public static final Component CHAT_CLEARED_BY_PREFIX = PREFIX
            .append(Component.text("Chat has been cleared by ", NamedTextColor.WHITE));

    public static final Component CLEAR_CHAT_TITLE = Component.text("CLEAR CHAT", CUSTOM, TextDecoration.BOLD);

    public static final Component CANCEL = Component.text("CANCEL", NamedTextColor.RED, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component CLEAR_CHAT_ITEM_NAME = Component.text("Clear Chat", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component CLEAR_CHAT_LORE_1 = Component.text("This will clear the public chat", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component CLEAR_CHAT_LORE_2 = Component.text("for everyone currently online.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static Component clearChatLoreLines(int CLEAR_LINES) {
        return Component.text("You will send ", NamedTextColor.WHITE)
            .append(Component.text(CLEAR_LINES, CUSTOM))
            .append(Component.text(" ", CUSTOM))
            .append(Component.text("blank lines.", NamedTextColor.WHITE))
            .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component CONFIRM = Component.text("CONFIRM", NamedTextColor.GREEN, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static Component chatClearedBy(String clearer) {
        return PREFIX
            .append(Component.text("Chat has been cleared by ", NamedTextColor.WHITE))
            .append(Component.text(clearer, CUSTOM));
    }

    /** Plain-text start of the signed line, used to detect items that were already signed. */
    public static final String SIGNED_BY_PLAIN_PREFIX = "Signed by ";

    public static Component signedBy(String playerName) {
        return Component.text(SIGNED_BY_PLAIN_PREFIX, NamedTextColor.WHITE)
                .append(Component.text(playerName, CUSTOM))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component SIGN_NEEDS_ITEM = PREFIX
            .append(Component.text("You must be holding an item to sign it.", NamedTextColor.RED));

    public static final Component SIGN_NO_LORE = PREFIX
            .append(Component.text("This item cannot have lore added to it.", NamedTextColor.RED));

    public static final Component SIGN_ALREADY_SIGNED = PREFIX
            .append(Component.text("This item has already been signed.", NamedTextColor.RED));

    public static final Component SIGN_SUCCESS = PREFIX
            .append(Component.text("Item signed.", NamedTextColor.GREEN));

    public static final Component STATUS_REMOVED = Component.text("Removed", NamedTextColor.RED);

    public static final Component STATUS_REPLACED = Component.text("Replaced", NamedTextColor.YELLOW);

    public static final Component STATUS_EXPIRED = Component.text("Expired", NamedTextColor.GRAY);

    public static final Component STATUS_ACTIVE = Component.text("Active", NamedTextColor.GREEN);

    public static final Component STATUS_COMPLETED = Component.text("Completed", NamedTextColor.GRAY);

    public static final Component STAFF_CHAT_ENABLED = PREFIX
            .append(Component.text("Staff chat has been ", NamedTextColor.WHITE))
            .append(Component.text("enabled", NamedTextColor.GREEN))
            .append(Component.text(".", NamedTextColor.WHITE));

    public static final Component STAFF_CHAT_DISABLED = PREFIX
            .append(Component.text("Staff chat has been ", NamedTextColor.WHITE))
            .append(Component.text("disabled", NamedTextColor.RED))
            .append(Component.text(".", NamedTextColor.WHITE));

    public static final Component MESSAGE_5 = Component.text(" ")
            .append(Component.text("» ", NamedTextColor.DARK_GRAY));

    public static final Component MESSAGE_6 = Component.text(" » ", NamedTextColor.AQUA);

    public static Component susPlayersTitle(int susPage) {
        return Component.text("SUS PLAYERS ", CUSTOM, TextDecoration.BOLD)
            .append(Component.text("» ", NamedTextColor.DARK_GRAY))
            .append(Component.text(susPage, NamedTextColor.WHITE));
    }

    public static Component susPlayerName(String susPlayerName) {
        return Component.text(susPlayerName, CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component SUS_PREVIOUS_PAGE = Component.text("Previous Page", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static Component susPage(int susPage, int totalPages) {
        return Component.text("Page ", CUSTOM, TextDecoration.BOLD)
            .append(Component.text(susPage, CUSTOM, TextDecoration.BOLD))
            .append(Component.text(" ", CUSTOM, TextDecoration.BOLD))
            .append(Component.text("/ ", NamedTextColor.WHITE))
            .append(Component.text(totalPages, NamedTextColor.WHITE))
            .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component SUS_NEXT_PAGE = Component.text("Next Page", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static Component addSusReasonTitle(String susPlayerName) {
        return Component.text("ADD SUS REASON ", CUSTOM, TextDecoration.BOLD)
            .append(Component.text("» ", NamedTextColor.DARK_GRAY))
            .append(Component.text(susPlayerName, NamedTextColor.WHITE));
    }

    public static final Component SUS_BACK = Component.text("Back", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static Component deleteSusReasonTitle(String susPlayerName) {
        return Component.text("DELETE SUS REASON ", CUSTOM, TextDecoration.BOLD)
            .append(Component.text("» ", NamedTextColor.DARK_GRAY))
            .append(Component.text(susPlayerName, NamedTextColor.WHITE));
    }

    public static final Component CONFIRM_DELETE_TITLE = Component.text("CONFIRM DELETE", CUSTOM, TextDecoration.BOLD);

    public static final Component SUS_CANCEL = Component.text("Cancel", NamedTextColor.RED, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component DELETE_SUS_REASON_ITEM = Component.text("Delete SUS Reason", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static Component deleteLorePlayer(String susPlayerName) {
        return Component.text("Player: ", NamedTextColor.WHITE)
            .append(Component.text(susPlayerName, CUSTOM))
            .decoration(TextDecoration.ITALIC, false);
    }

    public static Component deleteLoreReason(String noteReason) {
        return Component.text("Reason: ", NamedTextColor.WHITE)
            .append(Component.text(noteReason, CUSTOM))
            .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component CANNOT_BE_UNDONE = Component.text("This cannot be undone.", NamedTextColor.RED)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component SUS_CONFIRM = Component.text("Confirm", NamedTextColor.GREEN, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static Component susReasonOption(String reasonDisplayName) {
        return Component.text(reasonDisplayName, CUSTOM)
            .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component CLICK_TO_ADD_REASON = Component.text("Click to add this SUS reason.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static Component susNoteOption(String noteReason) {
        return Component.text(noteReason, CUSTOM)
            .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component CLICK_TO_REMOVE_REASON = Component.text("Click to remove this reason.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    // ============================================================
    // General
    // ============================================================

    public static final Component PLAYER_NOT_FOUND = error("That player could not be identified.");
    public static final Component UNKNOWN_PLAYER = error("That player has never joined the network and cannot be identified.");
    public static final Component REASON_NOT_FOUND = error("That is not a valid punishment reason.");
    public static final Component REASON_TEXT_MISSING = error("Add a reason after the tier, e.g. #CHAT_1 being silly");
    public static final Component CUSTOM_REASON_TOO_LONG = error("That reason is too long (max 255 characters).");

    public static Component missingTier(java.util.List<String> tiers) {
        return error("Pick a listed reason, or put a tier before your own reason: "
                + String.join(", ", tiers));
    }

    /**
     * Picks the right error for reason words that did not resolve:
     * no tier first, no reason after the tier, or reason too long.
     */
    public static Component reasonError(
            me.sbpro.cyberstaff.reason.ReasonManager reasons,
            String[] words
    ) {
        return switch (reasons.problem(words)) {
            case MISSING_TIER -> missingTier(reasons.tierIds());
            case MISSING_TEXT -> REASON_TEXT_MISSING;
            case TOO_LONG -> CUSTOM_REASON_TOO_LONG;
        };
    }
    public static final Component INVALID_PUNISHMENT = error("The punishment configuration for this offence is invalid.");
    public static final Component DATABASE_ERROR = error("A database error occurred. Please try again.");
    public static final Component RELOAD_SUCCESS = PREFIX.append(Component.text("Configuration reloaded.", NamedTextColor.GREEN));

    // ============================================================
    // Usage
    // ============================================================

    public static final Component STAFF_RELOAD_USAGE = usage("/cyberstaff reload");
    public static final Component OFFEND_USAGE = usage("/offend <player> <reason | tier custom reason>");
    public static final Component OFFENCE_USAGE = usage("/offence <new|list|change|remove|reset> ...");
    public static final Component OFFENCE_REMOVE_USAGE = usage("/offence remove <player>");
    public static final Component OFFENCE_NEW_USAGE = usage("/offence new <player> <reason | tier custom reason>");
    public static final Component OFFENCE_CHECK_USAGE = usage("/offence check <player>");
    public static final Component OFFENCE_CHANGE_USAGE = usage("/offence change <player> <new reason>");
    public static final Component OFFENCE_RESET_USAGE = usage("/offence reset <player>");
    public static final Component SUS_USAGE = usage("/sus [add|remove] ...");
    public static final Component SUS_ADD_USAGE = usage("/sus add [player] [reason] [1-5]");
    public static final Component SUS_REMOVE_USAGE = usage("/sus remove [player] [reason]");
    public static final Component SUS_REASON_TOO_LONG = error("That suspicion reason is too long.");

    // ============================================================
    // Offence lists and history
    // ============================================================

    private static final String LINE = "━━━━━━━━━━━━━━━━━━━━━━━━━━━━";

    private static Component line() {
        return Component.text(LINE, NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH);
    }

    private static Component brandHeader(String title) {
        return Component.text("Cyber", BRAND, TextDecoration.BOLD)
                .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                .append(Component.text(title, NamedTextColor.WHITE));
    }

    public static final Component OFFENCE_HISTORY_HEADER = Component.text()
            .append(line()).appendNewline().append(brandHeader("Offence History")).appendNewline().append(line()).build();

    public static final Component OFFENCE_HISTORY_EMPTY = Component.text("No offences have been recorded.", NamedTextColor.GRAY);

    public static final Component OFFENCE_LIST_HEADER = Component.text()
            .append(line()).appendNewline().append(brandHeader("Punishment Reasons")).appendNewline().append(line()).build();

    public static final Component OFFENCE_LIST_EMPTY = Component.text("No punishment reasons are configured.", NamedTextColor.GRAY);

    public static Component offenceListTier(String tier) {
        return Component.text(tier, NamedTextColor.GREEN, TextDecoration.BOLD);
    }

    public static Component offenceListReason(String reason) {
        return Component.text("• ", NamedTextColor.DARK_GRAY).append(Component.text(reason, NamedTextColor.WHITE));
    }

    public static Component offenceHistoryEntry(int offence, String reason, String tier, String punishment,
                                                String staff, String date, Component status) {
        return Component.text()
                .append(Component.text("#", NamedTextColor.DARK_GRAY))
                .append(Component.text(offence, NamedTextColor.WHITE))
                .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                .append(Component.text(reason, NamedTextColor.WHITE)).appendNewline()
                .append(detail(" Tier: ", tier)).appendNewline()
                .append(detail(" Punishment: ", punishment)).appendNewline()
                .append(detail(" Staff: ", staff)).appendNewline()
                .append(detail(" Date: ", date)).appendNewline()
                .append(Component.text(" Status: ", NamedTextColor.GRAY)).append(status)
                .build();
    }

    private static Component detail(String label, String value) {
        return Component.text(label, NamedTextColor.GRAY).append(Component.text(value, NamedTextColor.WHITE));
    }

    // ============================================================
    // Punishment feedback
    // ============================================================

    public static Component noActivePunishment(String player) {
        return PREFIX
                .append(Component.text(player, CUSTOM))
                .append(Component.text(" does not have an active punishment.", NamedTextColor.GRAY));
    }

    public static Component punishmentRemoved(String player, int offence) {
        return PREFIX
                .append(Component.text("Removed the active punishment from ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(". (", NamedTextColor.WHITE))
                .append(Component.text("Offence #" + offence, NamedTextColor.GRAY))
                .append(Component.text(")", NamedTextColor.WHITE));
    }

    public static Component punishmentChanged(String player, String reason, String tier, int offence) {
        return Component.text()
                .append(PREFIX).append(Component.text("Changed ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM)).append(Component.text("'s punishment.", NamedTextColor.WHITE)).appendNewline()
                .append(PREFIX).append(detail("Reason: ", reason)).appendNewline()
                .append(PREFIX).append(detail("Tier: ", tier)).appendNewline()
                .append(PREFIX).append(detail("Offence: #", String.valueOf(offence)))
                .build();
    }

    public static Component historyReset(String player) {
        return Component.text()
                .append(PREFIX).append(Component.text("Completely reset the punishment history of ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM)).append(Component.text(".", NamedTextColor.WHITE)).appendNewline()
                .append(PREFIX).append(Component.text("Their next offence will now start at ", NamedTextColor.GRAY))
                .append(Component.text("#1", CUSTOM)).append(Component.text(".", NamedTextColor.GRAY))
                .build();
    }

    public static Component resetFailed(String player) {
        return PREFIX
                .append(Component.text("Failed to reset the punishment history of ", NamedTextColor.RED))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(".", NamedTextColor.RED));
    }

    public static List<Component> punishmentIssued(String player, String reason, PunishmentTier tier, int offence, Punishment punishment) {
        return issued(Component.text("Punishment issued.", NamedTextColor.GREEN), player, reason, tier, offence, punishment.display());
    }

    private static List<Component> issued(Component title, String player, String reason, PunishmentTier tier, int offence, String punishment) {
        return List.of(
                PREFIX.append(title),
                Component.empty(),
                summaryLine("Player: ", player),
                summaryLine("Reason: ", reason),
                summaryLine("Tier: ", tier.displayName()),
                summaryLine("Offence: #", String.valueOf(offence)),
                summaryLine("Punishment: ", punishment)
        );
    }

    private static Component summaryLine(String label, String value) {
        return Component.text(label, NamedTextColor.GRAY).append(Component.text(value, NamedTextColor.WHITE));
    }

    // ============================================================
    // Ban / mute screens
    // ============================================================

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    public static String formatDate(Instant instant) {
        return DATE_FORMAT.format(instant);
    }

    private static String expiry(OffenceRecord record) {
        return durationText(record);
    }

    /** "60 Days (until 31/01/2027 14:00)" or "Permanent" - the same on the ban screen and for staff. */
    public static String durationText(OffenceRecord record) {
        if (record.expiresAt() == null) {
            return "Permanent";
        }
        return prettyDuration(record.duration()) + " (until " + formatDate(record.expiresAt()) + ")";
    }

    /** "60d" -> "60 Days", "1mo" -> "1 Month", "permanent" -> "Permanent". */
    public static String prettyDuration(String duration) {
        if (duration == null || duration.isBlank() || duration.equalsIgnoreCase("permanent")) {
            return "Permanent";
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("^(\\d+)(mo|m|h|d|w|y)$", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(duration.trim());
        if (!matcher.matches()) {
            return duration;
        }
        long amount = Long.parseLong(matcher.group(1));
        String unit = switch (matcher.group(2).toLowerCase()) {
            case "m" -> "Minute";
            case "h" -> "Hour";
            case "d" -> "Day";
            case "w" -> "Week";
            case "mo" -> "Month";
            default -> "Year";
        };
        return amount + " " + unit + (amount == 1 ? "" : "s");
    }

    /** "60 Days Ban", "Permanent Ban", "Warning". */
    public static String punishmentText(me.sbpro.cyberstaff.punishment.PunishmentType type, String duration) {
        if (type == me.sbpro.cyberstaff.punishment.PunishmentType.WARNING) {
            return "Warning";
        }
        return prettyDuration(duration) + " " + type.getDisplayName();
    }

    private static Component banDetail(String label, String value) {
        return Component.text(label + " » ", NamedTextColor.RED).append(Component.text(value, NamedTextColor.WHITE));
    }

    public static Component banScreen(OffenceRecord record) {
        Component bar = Component.text(LINE, NamedTextColor.DARK_GRAY);
        return Component.text()
                .appendNewline()
                .append(bar).appendNewline()
                .append(Component.text("Cyber", BRAND, TextDecoration.BOLD)).appendNewline()
                .append(bar).appendNewline().appendNewline()
                .append(Component.text("YOU HAVE BEEN PUNISHED", NamedTextColor.RED, TextDecoration.BOLD)).appendNewline().appendNewline()
                .append(banDetail("Staff Member", record.staffName())).appendNewline()
                .append(banDetail("Reason", record.reasonName())).appendNewline()
                .append(banDetail("Duration", durationText(record))).appendNewline()
                .append(banDetail("Date", formatDate(record.startedAt()))).appendNewline().appendNewline()
                .append(bar).appendNewline()
                .append(Component.text("APPEAL", NamedTextColor.RED, TextDecoration.BOLD)).appendNewline()
                .append(Component.text("Join our Discord to appeal your punishment", NamedTextColor.WHITE)).appendNewline()
                .append(Component.text("https://discord.gg/A97Dkcb7TU", NamedTextColor.AQUA, TextDecoration.UNDERLINED)).appendNewline()
                .append(bar)
                .build();
    }

    public static Component muted(OffenceRecord record) {
        return PREFIX
                .append(Component.text("You are currently muted.", NamedTextColor.RED))
                .append(Component.text(" Reason: ", NamedTextColor.GRAY))
                .append(Component.text(record.reasonName(), NamedTextColor.WHITE))
                .append(Component.text(" | Expires: ", NamedTextColor.GRAY))
                .append(Component.text(expiry(record), NamedTextColor.WHITE));
    }

    public static Component muteScreen(OffenceRecord record) {
        return muted(record);
    }

    // ============================================================
    // SUS
    // ============================================================

    public static final Component SUS_PLAYER_ONLY = PLAYER_ONLY;

    public static Component susAdded(SusNote note) {
        return PREFIX
                .append(Component.text("Added SUS to ", NamedTextColor.WHITE))
                .append(Component.text(note.playerName(), CUSTOM))
                .append(Component.text(": ", NamedTextColor.WHITE))
                .append(Component.text(note.reason(), CUSTOM));
    }

    public static Component susRemoved(SusNote note) {
        return PREFIX
                .append(Component.text("Removed SUS from ", NamedTextColor.WHITE))
                .append(Component.text(note.playerName(), CUSTOM))
                .append(Component.text(": ", NamedTextColor.WHITE))
                .append(Component.text(note.reason(), CUSTOM));
    }

    public static Component susAlreadyExists(String player, String reason) {
        return PREFIX
                .append(Component.text("That SUS reason already exists for ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component susReasonNotFound(String player, String reason) {
        return PREFIX
                .append(Component.text("That SUS reason does not exist for ", NamedTextColor.RED))
                .append(Component.text(player, NamedTextColor.WHITE))
                .append(Component.text(".", NamedTextColor.RED));
    }

    // ---------------------------------------------------- SUS confidence

    private static final String[] CONFIDENCE_LABELS = {
            "Not very sure", "Slightly sure", "Fairly sure", "Very sure", "Certain"
    };

    private static final NamedTextColor[] CONFIDENCE_COLOURS = {
            NamedTextColor.RED, NamedTextColor.GOLD, NamedTextColor.YELLOW,
            NamedTextColor.GREEN, NamedTextColor.DARK_GREEN
    };

    public static NamedTextColor confidenceColour(int confidence) {
        return CONFIDENCE_COLOURS[SusNote.clampConfidence(confidence) - 1];
    }

    public static String confidenceLabel(int confidence) {
        return CONFIDENCE_LABELS[SusNote.clampConfidence(confidence) - 1];
    }

    /** "4/5" in the confidence colour. */
    public static Component susConfidence(int confidence) {
        return Component.text(SusNote.clampConfidence(confidence) + "/5", confidenceColour(confidence));
    }

    /** Head lore line: "Hacking 4/5 - SBPro". */
    public static Component susHeadNote(SusNote note) {
        return Component.text(note.reason(), NamedTextColor.WHITE)
                .append(Component.text(" ", NamedTextColor.WHITE))
                .append(susConfidence(note.confidence()))
                .append(Component.text(" - " + note.staffName(), NamedTextColor.GRAY))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component susAverageConfidence(double average) {
        return Component.text("Average confidence: ", NamedTextColor.WHITE)
                .append(Component.text(String.format(java.util.Locale.ROOT, "%.1f/5", average),
                        confidenceColour((int) Math.round(average))))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component SUS_LORE_MANAGE = Component.text("Click to manage this player", CUSTOM)
            .decoration(TextDecoration.ITALIC, false);

    public static Component susConfidenceTitle(String reason) {
        return Component.text("HOW SURE? ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(reason, NamedTextColor.WHITE));
    }

    public static Component confidencePaneName(int confidence) {
        return Component.text(confidence + "/5 - " + confidenceLabel(confidence), confidenceColour(confidence), TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component CONFIDENCE_LORE_PICK = Component.text("Click to pick this confidence.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component CONFIDENCE_LORE_CURRENT = Component.text("Current confidence", NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false);

    public static Component susAddedWithConfidence(SusNote note) {
        return PREFIX
                .append(Component.text("Added SUS to ", NamedTextColor.WHITE))
                .append(Component.text(note.playerName(), CUSTOM))
                .append(Component.text(": ", NamedTextColor.WHITE))
                .append(Component.text(note.reason(), CUSTOM))
                .append(Component.text(" (", NamedTextColor.WHITE))
                .append(susConfidence(note.confidence()))
                .append(Component.text(")", NamedTextColor.WHITE));
    }

    public static Component susConfidenceUpdated(String player, String reason, int confidence) {
        return PREFIX
                .append(Component.text("Changed your confidence for ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(" (", NamedTextColor.WHITE))
                .append(Component.text(reason, CUSTOM))
                .append(Component.text(") to ", NamedTextColor.WHITE))
                .append(susConfidence(confidence))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component susAlreadyAddedByYou(String player, String reason) {
        return PREFIX
                .append(Component.text("You have already added ", NamedTextColor.RED))
                .append(Component.text(reason, NamedTextColor.WHITE))
                .append(Component.text(" for ", NamedTextColor.RED))
                .append(Component.text(player, NamedTextColor.WHITE))
                .append(Component.text(". Change your confidence instead.", NamedTextColor.RED));
    }

    public static final Component SUS_INVALID_CONFIDENCE = error("Confidence must be a number from 1 to 5.");
    public static final Component SUS_NO_OWN_NOTES = error("You have not added any SUS reasons for this player.");
    public static final Component SUS_NO_NOTES = error("This player has no SUS reasons.");

    // ---------------------------------------------------- SUS player dialog

    public static Component susDialogTitle(String player) {
        return Component.text(player, CUSTOM, TextDecoration.BOLD);
    }

    public static Component susDialogBody(List<SusNote> notes) {
        if (notes.isEmpty()) {
            return Component.text("No SUS reasons yet.", NamedTextColor.GRAY);
        }
        var builder = Component.text()
                .append(Component.text("SUS reasons:", CUSTOM, TextDecoration.BOLD));
        for (SusNote note : notes) {
            builder.append(Component.newline())
                    .append(Component.text(note.reason(), NamedTextColor.WHITE))
                    .append(Component.text(" ", NamedTextColor.WHITE))
                    .append(susConfidence(note.confidence()))
                    .append(Component.text(" - " + note.staffName(), NamedTextColor.GRAY));
        }
        return builder.build();
    }

    public static Component susDialogButton(String label) {
        return Component.text(label, CUSTOM);
    }

    public static Component susDialogButtonOffline(String label) {
        return Component.text(label + " (Offline)", NamedTextColor.GRAY);
    }

    public static Component susDialogTooltip(String text) {
        return Component.text(text, NamedTextColor.WHITE);
    }

    public static final Component SUS_DIALOG_BACK = Component.text("Back", NamedTextColor.WHITE);

    // ---------------------------------------------------- SUS reason / note menus

    public static final Component SUS_ADD_NOTE_ITEM = Component.text("Add SUS Note", NamedTextColor.GREEN, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component SUS_ADD_NOTE_LORE = Component.text("Pick a player, a reason, then how sure you are.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static Component susPickPlayerTitle(int page) {
        return Component.text("PICK A PLAYER ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(page, NamedTextColor.WHITE));
    }

    public static final Component SUS_PICK_PLAYER_LORE = Component.text("Click to add a SUS reason.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static Component susPickerExistingNotes(int count) {
        return Component.text("Already has " + count + " SUS reason" + (count == 1 ? "" : "s"), NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component SUS_OTHER_ITEM =Component.text("Other", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component SUS_OTHER_LORE = Component.text("Click to type your own SUS reason.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component SUS_CUSTOM_TITLE = Component.text("Custom SUS Reason", CUSTOM);
    public static final Component REASON_INPUT_LABEL = Component.text("Reason", NamedTextColor.WHITE);

    // Text input dialogs
    public static final Component TEXT_INPUT_CONFIRM = Component.text("Confirm", NamedTextColor.GREEN);
    public static final Component TEXT_INPUT_CANCEL = Component.text("Cancel", NamedTextColor.RED);

    public static Component susReasonAddedByYou(int confidence) {
        return Component.text("You added this: ", NamedTextColor.WHITE)
                .append(susConfidence(confidence))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component CLICK_TO_CHANGE_CONFIDENCE = Component.text("Click to change your confidence.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static Component susReasonOtherStaff(int count) {
        return Component.text("Added by " + count + " other staff", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component changeConfidenceTitle(String player) {
        return Component.text("CHANGE CONFIDENCE ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(player, NamedTextColor.WHITE));
    }

    public static Component noteLoreConfidence(int confidence) {
        return Component.text("Confidence: ", NamedTextColor.WHITE)
                .append(susConfidence(confidence))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component noteLoreAddedBy(String staff) {
        return Component.text("Added by: ", NamedTextColor.WHITE)
                .append(Component.text(staff, CUSTOM))
                .decoration(TextDecoration.ITALIC, false);
    }

    // ---------------------------------------------------- /report

    /** Shown to regular players, so it is not the STAFF prefix. */
    public static final Component REPORT_PREFIX = Component.text()
            .append(Component.text("REPORT", CUSTOM, TextDecoration.BOLD))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .build();

    public static final Component REPORT_USAGE = REPORT_PREFIX
            .append(Component.text("Usage: /report <player>", NamedTextColor.RED));

    public static final Component REPORT_SELF = REPORT_PREFIX
            .append(Component.text("You can't report yourself.", NamedTextColor.RED));

    public static Component reportTitle(String player) {
        return Component.text("REPORT ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(player, NamedTextColor.WHITE));
    }

    public static Component reportReasonName(String reason) {
        return Component.text(reason, CUSTOM, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component REPORT_CLICK_TO_REPORT = Component.text("Click to report for this.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component REPORT_ALL_REASONS = Component.text("All Reasons", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component REPORT_ALL_REASONS_LORE = Component.text("See every reason, or write your own.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component REPORT_OTHER_LORE = Component.text("Click to write your own reason.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component REPORT_CUSTOM_TITLE = Component.text("Report Reason", CUSTOM);

    public static Component reportSent(String player, String reason) {
        return REPORT_PREFIX
                .append(Component.text("Thanks! You reported ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(" for ", NamedTextColor.WHITE))
                .append(Component.text(reason, CUSTOM))
                .append(Component.text(". Staff will look into it.", NamedTextColor.WHITE));
    }

    public static Component reportCooldown(String player, String reason, java.time.Duration left) {
        long minutes = left.toMinutes();
        long seconds = left.toSecondsPart();
        String time = minutes > 0 ? minutes + "m " + seconds + "s" : seconds + "s";
        return REPORT_PREFIX
                .append(Component.text("You already reported ", NamedTextColor.RED))
                .append(Component.text(player, NamedTextColor.WHITE))
                .append(Component.text(" for ", NamedTextColor.RED))
                .append(Component.text(reason, NamedTextColor.WHITE))
                .append(Component.text(" recently. Try again in " + time + ".", NamedTextColor.RED));
    }

    // Staff /reports list

    public static Component reportsListTitle(int page) {
        return Component.text("REPORTS ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(page, NamedTextColor.WHITE));
    }

    public static Component reportsTotal(int count) {
        return Component.text("Reports: ", NamedTextColor.WHITE)
                .append(Component.text(count, CUSTOM))
                .decoration(TextDecoration.ITALIC, false);
    }

    /** "Hacking - by Steve (5m ago)" */
    public static Component reportLoreLine(me.sbpro.cyberstaff.report.Report report) {
        return Component.text(report.reason(), NamedTextColor.WHITE)
                .append(Component.text(" - by ", NamedTextColor.GRAY))
                .append(Component.text(report.reporterName(), CUSTOM))
                .append(Component.text(" (" + timeAgo(report.createdAt()) + ")", NamedTextColor.GRAY))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component reportsMore(int count) {
        return Component.text("...and " + count + " more", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false);
    }

    // Reports section in /sus lore and the SUS dialog

    public static final Component SUS_REPORTS_HEADER = Component.text("Reports:", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    /** "Hacking: 3" */
    public static Component susReportCount(String reason, int count) {
        return Component.text(reason + ": ", NamedTextColor.WHITE)
                .append(Component.text(count, CUSTOM))
                .decoration(TextDecoration.ITALIC, false);
    }

    // Clearing reports

    public static final Component CLEAR_REPORTS_TITLE = Component.text("Clear Reports", NamedTextColor.RED, TextDecoration.BOLD);
    public static final Component CLEAR_REPORTS_YES = Component.text("Clear", NamedTextColor.RED);
    public static final Component CLEAR_REPORTS_NO = Component.text("Cancel", NamedTextColor.WHITE);

    public static Component clearReportsBody(String player, int count) {
        return Component.text("Remove all ", NamedTextColor.WHITE)
                .append(Component.text(count, CUSTOM))
                .append(Component.text(" player report" + (count == 1 ? "" : "s") + " on ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text("? This cannot be undone. Staff SUS notes are kept.", NamedTextColor.WHITE));
    }

    public static Component reportsCleared(String player, int count) {
        return PREFIX
                .append(Component.text("Cleared ", NamedTextColor.WHITE))
                .append(Component.text(count, CUSTOM))
                .append(Component.text(" report" + (count == 1 ? "" : "s") + " on ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    /** Reports section for the SUS dialog body (empty if none). */
    public static Component susDialogReports(java.util.Map<String, Integer> counts) {
        if (counts.isEmpty()) {
            return Component.empty();
        }
        var builder = Component.text()
                .append(Component.newline())
                .append(Component.newline())
                .append(Component.text("Reports:", CUSTOM, TextDecoration.BOLD));
        counts.forEach((reason, count) -> builder
                .append(Component.newline())
                .append(Component.text(reason + ": ", NamedTextColor.WHITE))
                .append(Component.text(count, CUSTOM)));
        return builder.build();
    }

    private static String timeAgo(Instant when) {
        long seconds = Math.max(0, java.time.Duration.between(when, Instant.now()).getSeconds());
        if (seconds < 60) return seconds + "s ago";
        if (seconds < 3600) return (seconds / 60) + "m ago";
        if (seconds < 86400) return (seconds / 3600) + "h ago";
        return (seconds / 86400) + "d ago";
    }

    // ---------------------------------------------------- /invsee

    public static final Component INVSEE_USAGE = usage("/invsee <player>");
    public static Component invseeTitle(String player) {
        return Component.text(player + "'s Inventory", CUSTOM, TextDecoration.BOLD);
    }

    public static final Component INVSEE_SELF = error("You can't invsee yourself.");

    public static Component invseeOpened(String player, boolean canEdit) {
        return PREFIX
                .append(Component.text("Viewing ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text("'s inventory" + (canEdit ? "." : " (view only)."), NamedTextColor.WHITE));
    }

    private static Component error(String text) {
        return PREFIX.append(Component.text(text, NamedTextColor.RED));
    }

    private static Component usage(String usage) {
        return PREFIX.append(Component.text("Usage: " + usage, NamedTextColor.RED));
    }

    // ============================================================
    // Staff guide
    // ============================================================

    public static final Component STAFF_GUIDE_TITLE = guideTitle("Staff Guide");
    public static final Component STAFF_PROTOCOL_TITLE = guideTitle("Staff Protocol");
    public static final Component STAFF_COMMANDS_TITLE = guideTitle("Staff Commands");

    public static final Component GUIDE_BACK = Component.text("Back", NamedTextColor.WHITE);
    public static final Component GUIDE_CLOSE = Component.text("Close", NamedTextColor.WHITE);

    public static Component guideTitle(String title) {
        return Component.text(title, CUSTOM, TextDecoration.BOLD);
    }

    public static Component guideButton(String label) {
        return Component.text(label, CUSTOM);
    }

    public static Component guideHeading(String heading) {
        return Component.text(heading, CUSTOM, TextDecoration.BOLD);
    }

    public static Component guideStepNumber(int number) {
        return Component.text(number + ". ", CUSTOM);
    }

    public static Component guideCommand(String command) {
        return Component.text(command, CUSTOM);
    }

    // ============================================================
    // Vanish
    // ============================================================

    public static final Component VANISH_ACTION_BAR = Component.text("YOU ARE VANISHED", CUSTOM, TextDecoration.BOLD);

    // /vanish menu
    public static final Component VANISH_MENU_TITLE = Component.text("Vanish", CUSTOM, TextDecoration.BOLD);
    public static final Component VANISH_MENU_BODY = Component.text(
            "Toggle vanish, and choose what you can do while vanished.", NamedTextColor.WHITE);
    public static final Component VANISH_MENU_CLOSE_LABEL = Component.text("Close", NamedTextColor.WHITE);
    public static final Component VANISH_MENU_TOGGLE_TOOLTIP = Component.text(
            "Players can't see you. Staff of the same or a higher vanish level can.", NamedTextColor.WHITE);
    public static final Component VANISH_MENU_RESET_LABEL = Component.text("Reset Settings", NamedTextColor.RED);
    public static final Component VANISH_MENU_RESET_TOOLTIP = Component.text(
            "Puts every vanish setting back to its default.", NamedTextColor.WHITE);

    public static final Component VANISH_RULES_RESET = PREFIX
            .append(Component.text("Your vanish settings have been reset.", NamedTextColor.WHITE));

    public static Component vanishMenuToggleLabel(boolean vanished) {
        return Component.text("Vanish: ", NamedTextColor.WHITE)
                .append(vanished
                        ? Component.text("Enabled", NamedTextColor.GREEN)
                        : Component.text("Disabled", NamedTextColor.RED));
    }

    public static Component vanishMenuRuleLabel(String label, boolean enabled) {
        return Component.text(label + ": ", NamedTextColor.WHITE)
                .append(enabled
                        ? Component.text("Enabled", NamedTextColor.GREEN)
                        : Component.text("Disabled", NamedTextColor.RED));
    }

    public static Component vanishMenuRuleTooltip(String description, boolean defaultValue) {
        return Component.text(description + ".", NamedTextColor.WHITE)
                .append(Component.newline())
                .append(Component.text("Default: " + (defaultValue ? "Enabled" : "Disabled"), NamedTextColor.GRAY));
    }

    public static final Component VANISH_ENABLED = PREFIX
            .append(Component.text("You are now ", NamedTextColor.WHITE))
            .append(Component.text("vanished", CUSTOM))
            .append(Component.text(".", NamedTextColor.WHITE));

    public static final Component VANISH_DISABLED = PREFIX
            .append(Component.text("You are no longer ", NamedTextColor.WHITE))
            .append(Component.text("vanished", CUSTOM))
            .append(Component.text(".", NamedTextColor.WHITE));

    public static final Component VANISH_USAGE = usage("/vanish [player|list]");
    public static final Component VANISH_OTHERS_NO_PERMISSION = error("You do not have permission to vanish other players.");
    public static final Component PLAYER_NOT_ONLINE = error("That player is not online.");

    public static final Component SILENT_CONTAINER_TITLE = Component.text("Silent View (read only)", CUSTOM);

    public static final Component SILENT_CONTAINER_OPENED = PREFIX
            .append(Component.text("Opened silently (view only). Sneak + right-click to open it normally.", NamedTextColor.WHITE));


    public static Component vanishToggledOther(String name, boolean vanished) {
        return PREFIX
                .append(Component.text(name, CUSTOM))
                .append(Component.text(vanished ? " is now vanished." : " is no longer vanished.", NamedTextColor.WHITE));
    }

    /** Shown to staff who can still see the player when they vanish / unvanish. */
    public static Component vanishStaffNotice(String name, boolean vanished) {
        return PREFIX
                .append(Component.text(name, CUSTOM))
                .append(Component.text(vanished ? " has vanished." : " has unvanished.", NamedTextColor.WHITE));
    }

    public static Component vanishList(List<String> names) {
        if (names.isEmpty()) {
            return PREFIX.append(Component.text("Nobody is vanished.", NamedTextColor.WHITE));
        }
        return PREFIX
                .append(Component.text("Vanished (" + names.size() + "): ", NamedTextColor.WHITE))
                .append(Component.text(String.join(", ", names), CUSTOM));
    }

    /** Same format as the Cyber plugin's real join message. */
    public static Component fakeJoinMessage(Component displayName) {
        return Component.text("[", NamedTextColor.DARK_GRAY)
                .append(Component.text("+", NamedTextColor.GREEN, TextDecoration.BOLD))
                .append(Component.text("] ", NamedTextColor.DARK_GRAY))
                .append(displayName.colorIfAbsent(NamedTextColor.WHITE));
    }

    /** Same format as the Cyber plugin's real quit message. */
    public static Component fakeQuitMessage(Component displayName) {
        return Component.text("[", NamedTextColor.DARK_GRAY)
                .append(Component.text("-", NamedTextColor.RED, TextDecoration.BOLD))
                .append(Component.text("] ", NamedTextColor.DARK_GRAY))
                .append(displayName.colorIfAbsent(NamedTextColor.WHITE));
    }

    // ============================================================
    // Freeze
    // ============================================================

    public static final Component FREEZE_USAGE = usage("/freeze <player|@a>");

    public static final Component FREEZE_TITLE = Component.text("You are frozen", CUSTOM);

    public static Component freezeSubtitle(String staffName) {
        return Component.text("You have been frozen by ", NamedTextColor.WHITE)
                .append(Component.text(staffName, CUSTOM));
    }

    public static final Component FREEZE_BLOCKED = error("You can't do that while frozen.");

    public static Component unfrozenBy(String staffName) {
        return PREFIX
                .append(Component.text("You have been unfrozen by ", NamedTextColor.WHITE))
                .append(Component.text(staffName, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    public static Component freezeToggled(String name, boolean frozen) {
        return PREFIX
                .append(Component.text(name, CUSTOM))
                .append(Component.text(frozen ? " is now frozen." : " is no longer frozen.", NamedTextColor.WHITE));
    }

    public static Component freezeAllToggled(int count, boolean frozen) {
        return PREFIX
                .append(Component.text(frozen ? "Froze " : "Unfroze ", NamedTextColor.WHITE))
                .append(Component.text(count, CUSTOM))
                .append(Component.text(" player" + (count == 1 ? "" : "s") + ".", NamedTextColor.WHITE));
    }

    public static Component freezeLoggedOut(String name) {
        return PREFIX
                .append(Component.text(name, CUSTOM))
                .append(Component.text(" logged out while frozen. They will still be frozen when they rejoin.", NamedTextColor.WHITE));
    }

    // ============================================================
    // Inspect
    // ============================================================

    public static Component inspectUsage(String label) {
        return usage("/" + label + " <player>");
    }

    public static final Component INSPECT_UNKNOWN_PLAYER = error("That player has never joined.");

    public static Component inspectTitle(String player) {
        return Component.text(player, CUSTOM, TextDecoration.BOLD);
    }

    /** "Steve » Reports" */
    public static Component inspectSubTitle(String player, String page) {
        return Component.text(player, CUSTOM, TextDecoration.BOLD)
                .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                .append(Component.text(page, NamedTextColor.WHITE));
    }

    public static Component inspectBody(boolean online, boolean frozen, int susReasons, int reports) {
        var builder = Component.text()
                .append(Component.text("Status: ", NamedTextColor.WHITE))
                .append(online
                        ? Component.text("Online", NamedTextColor.GREEN)
                        : Component.text("Offline", NamedTextColor.RED));
        if (online) {
            builder.append(Component.newline())
                    .append(Component.text("Frozen: ", NamedTextColor.WHITE))
                    .append(frozen
                            ? Component.text("Yes", NamedTextColor.RED)
                            : Component.text("No", NamedTextColor.GREEN));
        }
        return builder
                .append(Component.newline())
                .append(Component.text("SUS reasons: ", NamedTextColor.WHITE))
                .append(Component.text(susReasons, CUSTOM))
                .append(Component.newline())
                .append(Component.text("Reports: ", NamedTextColor.WHITE))
                .append(Component.text(reports, CUSTOM))
                .build();
    }

    public static final Component INSPECT_NO_REPORTS = Component.text("No reports.", NamedTextColor.GRAY);

    public static Component inspectReportsHeader(int count) {
        return Component.text("Reports (" + count + "):", CUSTOM, TextDecoration.BOLD);
    }

    // ============================================================
    // Staff mode
    // ============================================================

    public static final Component STAFF_MODE_BOSSBAR = Component.text("STAFF MODE", CUSTOM, TextDecoration.BOLD);
    public static final Component VANISH_BOSSBAR = Component.text("VANISHED", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD);
    public static final Component STAFF_CHAT_BOSSBAR = Component.text("STAFF CHAT", NamedTextColor.GREEN, TextDecoration.BOLD);

    public static final Component STAFF_MODE_ENABLED = PREFIX
            .append(Component.text("You are now in ", NamedTextColor.WHITE))
            .append(Component.text("staff mode", CUSTOM))
            .append(Component.text(" and vanished. Your inventory and location will be given back when you leave it.", NamedTextColor.WHITE));

    public static final Component STAFF_MODE_DISABLED = PREFIX
            .append(Component.text("You are no longer in ", NamedTextColor.WHITE))
            .append(Component.text("staff mode", CUSTOM))
            .append(Component.text(".", NamedTextColor.WHITE));

    public static final Component STAFF_MODE_RESUMED = PREFIX
            .append(Component.text("You are still in ", NamedTextColor.WHITE))
            .append(Component.text("staff mode", CUSTOM))
            .append(Component.text(" (and vanished). Use ", NamedTextColor.WHITE))
            .append(Component.text("/staffmode", CUSTOM))
            .append(Component.text(" to leave it.", NamedTextColor.WHITE));

    public static final Component VANISH_BUILD_OFF = Component.text("Place & Break is off in your /vanish settings", NamedTextColor.RED);

    public static final Component VANISH_LOCKED_STAFF_MODE = PREFIX
            .append(Component.text("You can't unvanish while in staff mode. Leave it with ", NamedTextColor.RED))
            .append(Component.text("/staffmode", CUSTOM))
            .append(Component.text(" (you can still change your vanish settings).", NamedTextColor.RED));

    public static final Component STAFF_MODE_RECOVERED = PREFIX
            .append(Component.text("The server stopped while you were in staff mode, so your inventory has been given back.",
                    NamedTextColor.WHITE));

    public static final Component STAFF_MODE_REQUIRED = PREFIX
            .append(Component.text("You need to be in staff mode to do that. Use ", NamedTextColor.RED))
            .append(Component.text("/staffmode", CUSTOM))
            .append(Component.text(".", NamedTextColor.RED));

    public static final Component STAFF_MODE_SAVE_FAILED = error("Could not save your inventory, so staff mode was not turned on.");

    public static final Component STAFF_MODE_RESTORE_FAILED = error("Could not give your inventory back. Tell an admin (it's saved in CyberStaff/staffmode).");

    // ============================================================
    // /staff
    // ============================================================

    public static Component staffHelpHeader(String label) {
        return PREFIX
                .append(Component.text("Staff commands ", NamedTextColor.WHITE))
                .append(Component.text("(/" + label + " <command>)", NamedTextColor.GRAY))
                .append(Component.text(":", NamedTextColor.WHITE));
    }

    /** "/staff inspect <player> - Staff actions for a player." (click to put it in chat) */
    public static Component staffHelpLine(String label, String name, String usage, String description) {
        String command = "/" + label + " " + name;
        return Component.text(command, CUSTOM)
                .append(usage.isEmpty() ? Component.empty() : Component.text(" " + usage, NamedTextColor.GRAY))
                .append(Component.text(" - " + description, NamedTextColor.WHITE))
                .clickEvent(net.kyori.adventure.text.event.ClickEvent.suggestCommand(command + " "))
                .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(
                        Component.text("Click to use " + command, NamedTextColor.WHITE)));
    }

    public static Component staffUnknownSubcommand(String label) {
        return error("Unknown staff command. Use /" + label + " help.");
    }

    public static final Component STAFF_ONLINE_UNAVAILABLE = error("The online staff list isn't available (Cyber plugin missing).");

    // ============================================================
    // Anticheat flags
    // ============================================================

    /** Action bar for staff: "+1 anticheat flag » Steve (Speed)" */
    public static Component flagAlert(String player, String check) {
        return Component.text("+1 anticheat flag", CUSTOM, TextDecoration.BOLD)
                .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                .append(Component.text(player, NamedTextColor.WHITE))
                .append(Component.text(" (" + check + ")", NamedTextColor.GRAY));
    }

    public static Component flagsUsage(String label) {
        return usage("/" + label + " [player] | /" + label + " xray <player>");
    }

    public static Component flagsXrayHeader(String player) {
        return Component.text("XRAY ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(player, NamedTextColor.WHITE));
    }

    public static Component flagsXrayLine(String line) {
        return Component.text(" • ", NamedTextColor.DARK_GRAY).append(Component.text(line, NamedTextColor.GRAY));
    }

    public static Component flagsXrayOffline(String player) {
        return Component.text(player + " isn't online (xray stats are only kept while online).", NamedTextColor.RED);
    }

    public static Component flagsListTitle(int page) {
        return Component.text("FLAGS ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(page, NamedTextColor.WHITE));
    }

    public static Component flagsPlayerCount(int players) {
        return Component.text("Flagged players: ", NamedTextColor.WHITE)
                .append(Component.text(players, CUSTOM))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component flagsTotal(int total) {
        return Component.text("Flags: ", NamedTextColor.WHITE)
                .append(Component.text(total, CUSTOM))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component flagsLastFlag(Instant when) {
        return Component.text("Last flag: ", NamedTextColor.GRAY)
                .append(Component.text(timeAgo(when), NamedTextColor.WHITE))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component FLAGS_CLICK_TO_VIEW = Component.text("Click to view their flags", CUSTOM)
            .decoration(TextDecoration.ITALIC, false);

    public static Component flagsDialogTitle(String player) {
        return Component.text(player, CUSTOM, TextDecoration.BOLD)
                .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                .append(Component.text("Flags", NamedTextColor.WHITE));
    }

    /** Counts per check, then the newest flags with their details. */
    public static Component flagsDialogBody(me.sbpro.cyberstaff.anticheat.FlagSummary summary,
                                            List<me.sbpro.cyberstaff.anticheat.Flag> recent) {
        if (summary == null && recent.isEmpty()) {
            return Component.text("No anticheat flags.", NamedTextColor.GRAY);
        }

        var builder = Component.text();
        if (summary != null) {
            builder.append(Component.text("Flags (" + summary.total() + "):", CUSTOM, TextDecoration.BOLD));
            summary.counts().forEach((check, count) -> builder
                    .append(Component.newline())
                    .append(Component.text(check.displayName() + ": ", NamedTextColor.WHITE))
                    .append(Component.text(count, CUSTOM)));
        }

        if (!recent.isEmpty()) {
            builder.append(Component.newline()).append(Component.newline())
                    .append(Component.text("Newest:", CUSTOM, TextDecoration.BOLD));
            for (me.sbpro.cyberstaff.anticheat.Flag flag : recent) {
                builder.append(Component.newline())
                        .append(Component.text(flag.check().displayName(), CUSTOM))
                        .append(Component.text(" - " + flag.details(), NamedTextColor.WHITE))
                        .append(Component.text(" (" + timeAgo(flag.createdAt()) + ")", NamedTextColor.GRAY));
            }
        }
        return builder.build();
    }

    public static final Component CLEAR_FLAGS_TITLE = Component.text("Clear Flags", NamedTextColor.RED, TextDecoration.BOLD);

    public static Component clearFlagsBody(String player, int count) {
        return Component.text("Remove all ", NamedTextColor.WHITE)
                .append(Component.text(count, CUSTOM))
                .append(Component.text(" anticheat flag" + (count == 1 ? "" : "s") + " on ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text("? This cannot be undone.", NamedTextColor.WHITE));
    }

    public static Component flagsCleared(String player, int count) {
        return PREFIX
                .append(Component.text("Cleared ", NamedTextColor.WHITE))
                .append(Component.text(count, CUSTOM))
                .append(Component.text(" flag" + (count == 1 ? "" : "s") + " on ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    // Flags section in /sus lore and the SUS dialog (under Reports)

    public static final Component SUS_FLAGS_HEADER = Component.text("Flags:", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    /** Flags section for the SUS dialog body (empty if none). */
    public static Component susDialogFlags(java.util.Map<String, Integer> counts) {
        if (counts.isEmpty()) {
            return Component.empty();
        }
        var builder = Component.text()
                .append(Component.newline())
                .append(Component.newline())
                .append(Component.text("Flags:", CUSTOM, TextDecoration.BOLD));
        counts.forEach((check, count) -> builder
                .append(Component.newline())
                .append(Component.text(check + ": ", NamedTextColor.WHITE))
                .append(Component.text(count, CUSTOM)));
        return builder.build();
    }

    // ============================================================
    // /players
    // ============================================================

    public static Component playersUsage(String label) {
        return usage("/" + label + " [player]");
    }

    public static Component playersTitle(int page) {
        return Component.text("PLAYERS ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(page, NamedTextColor.WHITE));
    }

    public static Component playersCount(int players) {
        return Component.text("Listed players: ", NamedTextColor.WHITE)
                .append(Component.text(players, CUSTOM))
                .decoration(TextDecoration.ITALIC, false);
    }

    // ============================================================
    // /staff hub
    // ============================================================

    public static final Component HUB_TITLE = Component.text("Staff Hub", CUSTOM, TextDecoration.BOLD);

    public static final Component HUB_LOST_ITEMS_TITLE = Component.text("Lost Items", CUSTOM, TextDecoration.BOLD);

    public static final Component HUB_LOST_ITEMS_BODY = Component.text(
            "Where were the items lost? Pick one to see the items, take them or give them back.", NamedTextColor.WHITE);

    public static Component hubBody(boolean staffMode, boolean vanished, boolean staffChat) {
        return Component.text()
                .append(Component.text("Everything you need as staff in one place.", NamedTextColor.WHITE))
                .append(Component.newline()).append(Component.newline())
                .append(Component.text("Staff mode: ", NamedTextColor.WHITE)).append(onOff(staffMode))
                .append(Component.text("   Vanished: ", NamedTextColor.WHITE)).append(onOff(vanished))
                .append(Component.text("   Staff chat: ", NamedTextColor.WHITE)).append(onOff(staffChat))
                .build();
    }

    private static Component onOff(boolean on) {
        return on ? Component.text("On", NamedTextColor.GREEN) : Component.text("Off", NamedTextColor.RED);
    }

    /** "Staff Mode: On" */
    public static Component hubToggle(String label, boolean on) {
        return Component.text(label + ": ", NamedTextColor.WHITE).append(onOff(on));
    }

    /** Greyed out when it needs staff mode and you're not in it. */
    public static Component hubButton(String label, boolean available) {
        return Component.text(label, available ? CUSTOM : NamedTextColor.GRAY);
    }

    public static Component hubChatLock(boolean locked) {
        return Component.text("Chat: ", NamedTextColor.WHITE)
                .append(locked ? Component.text("Locked", NamedTextColor.RED) : Component.text("Open", NamedTextColor.GREEN));
    }

    // Head lore

    /** Green under 25%, yellow under 50%, gold under 75%, red above. */
    public static TextColor likelihoodColour(int percent) {
        if (percent < 25) {
            return NamedTextColor.GREEN;
        }
        if (percent < 50) {
            return NamedTextColor.YELLOW;
        }
        if (percent < 75) {
            return NamedTextColor.GOLD;
        }
        return NamedTextColor.RED;
    }

    public static Component headLikelihood(int percent) {
        return Component.text("Cheating likelihood: ", NamedTextColor.WHITE)
                .append(Component.text(percent + "%", likelihoodColour(percent), TextDecoration.BOLD))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component headOnline(boolean online) {
        return Component.text("Online: ", NamedTextColor.WHITE)
                .append(online
                        ? Component.text("Yes", NamedTextColor.GREEN)
                        : Component.text("No", NamedTextColor.RED))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component headPunishment(OffenceRecord active) {
        return Component.text("Punishment: ", NamedTextColor.WHITE)
                .append(active == null
                        ? Component.text("None", NamedTextColor.GREEN)
                        : Component.text(punishmentShort(active), NamedTextColor.RED))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component SUS_NOTES_HEADER = Component.text("SUS reasons:", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    /** Online, but no SUS reasons, reports or flags. */
    public static Component playersCleanName(String player) {
        return Component.text(player, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false);
    }

    // Sort

    public static final Component SORT_ITEM = Component.text("Sort", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component SORT_ITEM_LORE = Component.text("Left click: next  |  Right click: previous", NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false);

    /** "▶ Most Flags" (selected, green) or "  Name A-Z" (grey). */
    public static Component sortLine(String label, boolean selected) {
        return (selected
                ? Component.text("▶ " + label, NamedTextColor.GREEN, TextDecoration.BOLD)
                : Component.text("  " + label, NamedTextColor.GRAY))
                .decoration(TextDecoration.ITALIC, false);
    }
    public static final Component TAKE_ACTION_ITEM = Component.text("Take Action", NamedTextColor.RED, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component TAKE_ACTION_LORE = Component.text("Pick a player and punish them (/offend).", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    /** Status, active punishment, and how many SUS reasons / reports / flags they have. */
    public static Component playerDialogBody(boolean online, boolean frozen, OffenceRecord active, int likelihood,
                                             int susReasons, int reports, int flags) {
        var builder = Component.text()
                .append(Component.text("Cheating likelihood: ", NamedTextColor.WHITE))
                .append(Component.text(likelihood + "%", likelihoodColour(likelihood), TextDecoration.BOLD))
                .append(Component.newline())
                .append(Component.text("Status: ", NamedTextColor.WHITE))
                .append(online
                        ? Component.text("Online", NamedTextColor.GREEN)
                        : Component.text("Offline", NamedTextColor.RED));
        if (online) {
            builder.append(Component.newline())
                    .append(Component.text("Frozen: ", NamedTextColor.WHITE))
                    .append(frozen
                            ? Component.text("Yes", NamedTextColor.RED)
                            : Component.text("No", NamedTextColor.GREEN));
        }
        builder.append(Component.newline())
                .append(Component.text("Punishment: ", NamedTextColor.WHITE))
                .append(active == null
                        ? Component.text("None", NamedTextColor.GREEN)
                        : Component.text(punishmentShort(active), NamedTextColor.RED));
        return builder
                .append(Component.newline())
                .append(Component.text("SUS reasons: ", NamedTextColor.WHITE))
                .append(Component.text(susReasons, CUSTOM))
                .append(Component.newline())
                .append(Component.text("Reports: ", NamedTextColor.WHITE))
                .append(Component.text(reports, CUSTOM))
                .append(Component.newline())
                .append(Component.text("Flags: ", NamedTextColor.WHITE))
                .append(Component.text(flags, CUSTOM))
                .build();
    }

    /** "Ban - Hacking (60 Days, until 31/01/2027 14:00)" */
    private static String punishmentShort(OffenceRecord record) {
        if (record.punishmentType() == me.sbpro.cyberstaff.punishment.PunishmentType.WARNING) {
            return "Warning - " + record.reasonName();
        }
        return record.punishmentType().getDisplayName() + " - " + record.reasonName() + " (" + durationText(record) + ")";
    }

    // SUS clear all

    public static final Component CLEAR_SUS_TITLE = Component.text("Clear SUS Reasons", NamedTextColor.RED, TextDecoration.BOLD);

    public static Component clearSusBody(String player, int count) {
        return Component.text("Remove all ", NamedTextColor.WHITE)
                .append(Component.text(count, CUSTOM))
                .append(Component.text(" SUS reason" + (count == 1 ? "" : "s") + " on ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text("? This cannot be undone.", NamedTextColor.WHITE));
    }

    public static Component susCleared(String player, int count) {
        return PREFIX
                .append(Component.text("Cleared ", NamedTextColor.WHITE))
                .append(Component.text(count, CUSTOM))
                .append(Component.text(" SUS reason" + (count == 1 ? "" : "s") + " on ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE));
    }

    // Offences dialog

    public static Component offencesActive(OffenceRecord active) {
        return Component.text("Active: ", CUSTOM, TextDecoration.BOLD)
                .append(active == null
                        ? Component.text("None", NamedTextColor.GREEN).decoration(TextDecoration.BOLD, false)
                        : Component.text(punishmentShort(active), NamedTextColor.RED).decoration(TextDecoration.BOLD, false));
    }

    public static Component offencesHistoryHeader(int count) {
        return Component.text("History (" + count + "):", CUSTOM, TextDecoration.BOLD);
    }

    /** "#2 Hacking - 60 Days Ban - SBPro - 01/12/2026 Active" */
    public static Component offenceLine(OffenceRecord record) {
        Component status;
        if (record.removed()) {
            status = STATUS_REMOVED;
        } else if (record.replaced()) {
            status = STATUS_REPLACED;
        } else if (record.expired()) {
            status = STATUS_EXPIRED;
        } else if (record.active()) {
            status = STATUS_ACTIVE;
        } else {
            status = STATUS_COMPLETED;
        }
        return Component.text("#" + record.offenceNumber() + " ", NamedTextColor.GRAY)
                .append(Component.text(record.reasonName(), NamedTextColor.WHITE))
                .append(Component.text(" - " + punishmentText(record.punishmentType(), record.duration()), NamedTextColor.WHITE))
                .append(Component.text(" - " + record.staffName() + " - " + formatDate(record.startedAt()) + " ", NamedTextColor.GRAY))
                .append(status);
    }

    public static final Component RESET_HISTORY_TITLE = Component.text("Reset History", NamedTextColor.RED, TextDecoration.BOLD);

    public static Component resetHistoryBody(String player) {
        return Component.text("Delete ", NamedTextColor.WHITE)
                .append(Component.text(player, CUSTOM))
                .append(Component.text("'s whole offence history? Their next offence starts at #1 again. This cannot be undone.",
                        NamedTextColor.WHITE));
    }

    // ============================================================
    // /offend menu
    // ============================================================

    public static Component offendPlayersTitle(int page) {
        return Component.text("PUNISH ", NamedTextColor.RED, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text("Pick a player (" + page + ")", NamedTextColor.WHITE));
    }

    public static Component offendReasonsTitle(String player) {
        return Component.text("PUNISH ", NamedTextColor.RED, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(player, NamedTextColor.WHITE));
    }

    public static Component offendTiersTitle(String reason) {
        return Component.text("Tier for: ", NamedTextColor.WHITE)
                .append(Component.text(reason.length() > 24 ? reason.substring(0, 24) + "..." : reason, CUSTOM));
    }

    public static final Component OFFEND_CLICK_TO_PICK_PLAYER = Component.text("Click to punish this player.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component OFFEND_OFFLINE_PLAYER_ITEM = Component.text("Offline Player", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component OFFEND_OFFLINE_PLAYER_LORE = Component.text("Type the name of a player who isn't online.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component OFFEND_OFFLINE_PLAYER_TITLE = Component.text("Player Name", CUSTOM);
    public static final Component OFFEND_OFFLINE_PLAYER_LABEL = Component.text("Name", NamedTextColor.WHITE);

    public static Component offendReasonItem(String name) {
        return Component.text(name, CUSTOM, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false);
    }

    public static Component offendReasonTier(String tier) {
        return Component.text("Tier: ", NamedTextColor.GRAY)
                .append(Component.text(tier, NamedTextColor.WHITE))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component OFFEND_CLICK_TO_PUNISH = Component.text("Click to punish for this.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component OFFEND_CUSTOM_REASON_ITEM = Component.text("Custom Reason", CUSTOM, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component OFFEND_CUSTOM_REASON_LORE = Component.text("Type your own reason, then pick its tier.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component OFFEND_CUSTOM_REASON_TITLE = Component.text("Punishment Reason", CUSTOM);

    /** "#2: 1 Day Mute" */
    public static Component offendTierLine(int offence, String punishment) {
        return Component.text("#" + offence + ": ", NamedTextColor.GRAY)
                .append(Component.text(punishment, NamedTextColor.WHITE))
                .decoration(TextDecoration.ITALIC, false);
    }

    public static final Component OFFEND_CLICK_TO_PICK_TIER = Component.text("Click to use this tier.", NamedTextColor.WHITE)
            .decoration(TextDecoration.ITALIC, false);

    public static final Component OFFEND_CONFIRM_TITLE = Component.text("Confirm Punishment", NamedTextColor.RED, TextDecoration.BOLD);
    public static final Component OFFEND_CONFIRM = Component.text("Punish", NamedTextColor.RED);

    public static Component offendConfirmBody(String player, String reason, String tier, int offence, String punishment) {
        return Component.text()
                .append(Component.text("Player: ", NamedTextColor.WHITE)).append(Component.text(player, CUSTOM))
                .append(Component.newline())
                .append(Component.text("Reason: ", NamedTextColor.WHITE)).append(Component.text(reason, CUSTOM))
                .append(Component.newline())
                .append(Component.text("Tier: ", NamedTextColor.WHITE)).append(Component.text(tier, CUSTOM))
                .append(Component.newline())
                .append(Component.text("Offence: ", NamedTextColor.WHITE)).append(Component.text("#" + offence, CUSTOM))
                .append(Component.newline())
                .append(Component.text("Punishment: ", NamedTextColor.WHITE)).append(Component.text(punishment, NamedTextColor.RED))
                .build();
    }

    // ============================================================
    // Inventory rollback (/inventoryrollback, /ir)
    // ============================================================

    public static final Component ROLLBACK_USAGE = usage("/inventoryrollback [player] | forcebackup <player|all> | reload");
    public static final Component ROLLBACK_FORCE_USAGE = usage("/inventoryrollback forcebackup <player|all>");
    public static final Component ROLLBACK_RELOADED = PREFIX.append(Component.text("Inventory rollback config reloaded.", NamedTextColor.GREEN));
    public static final Component ROLLBACK_LOAD_ERROR = error("That backup could not be loaded. Check the console for details.");

    private static Component info(String before, String highlighted, String after) {
        return PREFIX.append(Component.text(before, NamedTextColor.WHITE))
                .append(Component.text(highlighted, CUSTOM))
                .append(Component.text(after, NamedTextColor.WHITE));
    }

    private static Component noItalic(Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }

    // Titles

    public static Component rollbackPlayersTitle(int page) {
        return Component.text("ROLLBACK ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(page, NamedTextColor.WHITE));
    }

    public static Component rollbackListTitle(String type, String player) {
        return Component.text(type.toUpperCase(java.util.Locale.ROOT) + " ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.DARK_GRAY))
                .append(Component.text(player, NamedTextColor.WHITE));
    }

    public static Component rollbackBackupTitle(String player) {
        return rollbackListTitle("Backup", player);
    }

    public static Component rollbackEnderChestTitle(String player) {
        return rollbackListTitle("Ender Chest", player);
    }

    public static Component rollbackTypesTitle(String player) {
        return Component.text("Inventory Rollback: ", CUSTOM, TextDecoration.BOLD)
                .append(Component.text(player, NamedTextColor.WHITE, TextDecoration.BOLD));
    }

    public static Component rollbackTypesBody(String player, boolean online, int total) {
        return Component.text()
                .append(Component.text("Backups of ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text("'s inventory, ender chest, health and XP. Pick which ones to look at.", NamedTextColor.WHITE))
                .append(Component.newline()).append(Component.newline())
                .append(Component.text("Online: ", NamedTextColor.WHITE))
                .append(online ? Component.text("Yes", NamedTextColor.GREEN) : Component.text("No", NamedTextColor.RED))
                .append(Component.text("   Backups: ", NamedTextColor.WHITE))
                .append(Component.text(total, CUSTOM))
                .build();
    }

    public static final Component ROLLBACK_FORCE_BUTTON = Component.text("Force Backup Now", CUSTOM);

    // Player list

    public static Component rollbackHeadBackups(int count) {
        return noItalic(Component.text("Backups: ", NamedTextColor.WHITE).append(Component.text(count, CUSTOM)));
    }

    public static Component rollbackHeadLatest(String time) {
        return noItalic(Component.text("Latest: ", NamedTextColor.WHITE).append(Component.text(time, CUSTOM)));
    }

    public static final Component ROLLBACK_HEAD_CLICK = noItalic(Component.text("Click to view their backups.", CUSTOM));

    public static final Component ROLLBACK_SEARCH_ITEM = noItalic(Component.text("Find Player", CUSTOM, TextDecoration.BOLD));
    public static final Component ROLLBACK_SEARCH_LORE = noItalic(Component.text("Open anyone's backups by name, even offline.", NamedTextColor.WHITE));
    public static final Component ROLLBACK_SEARCH_TITLE = Component.text("Find Player", CUSTOM, TextDecoration.BOLD);
    public static final Component ROLLBACK_SEARCH_LABEL = Component.text("Player name", NamedTextColor.WHITE);

    // Backup list

    public static Component rollbackEntryName(String time) {
        return noItalic(Component.text(time, CUSTOM, TextDecoration.BOLD));
    }

    /** "World: world_nether" */
    public static Component rollbackDetail(String label, String value) {
        return noItalic(Component.text(label + ": ", NamedTextColor.WHITE).append(Component.text(value, CUSTOM)));
    }

    public static final Component ROLLBACK_ENTRY_CLICK = noItalic(Component.text("Click to open this backup.", CUSTOM));

    public static Component rollbackBackupsCount(int count) {
        return noItalic(Component.text("Backups: ", NamedTextColor.WHITE).append(Component.text(count, CUSTOM)));
    }

    public static Component rollbackNoBackups(String player, String type) {
        return info("", player, " has no " + type.toLowerCase(java.util.Locale.ROOT) + " backups.");
    }

    // Backup buttons

    public static final Component ROLLBACK_SHULKERS_ITEM = noItalic(Component.text("Export to Shulker Boxes", CUSTOM, TextDecoration.BOLD));
    public static final List<Component> ROLLBACK_SHULKERS_LORE = List.of(
            noItalic(Component.text("Gives you shulker boxes with every", NamedTextColor.WHITE)),
            noItalic(Component.text("item in this backup.", NamedTextColor.WHITE)));

    public static final Component ROLLBACK_OVERWRITE_ITEM = noItalic(Component.text("Overwrite Inventory", NamedTextColor.RED, TextDecoration.BOLD));
    public static final List<Component> ROLLBACK_OVERWRITE_LORE = List.of(
            noItalic(Component.text("Replaces their whole inventory, armour", NamedTextColor.WHITE)),
            noItalic(Component.text("and off hand with this backup.", NamedTextColor.WHITE)));

    public static final Component ROLLBACK_TELEPORT_ITEM = noItalic(Component.text("Teleport", CUSTOM, TextDecoration.BOLD));
    public static final Component ROLLBACK_TELEPORT_LORE = noItalic(Component.text("Teleport to where this backup was taken.", CUSTOM));

    public static final Component ROLLBACK_ENDER_CHEST_ITEM = noItalic(Component.text("Ender Chest", CUSTOM, TextDecoration.BOLD));
    public static final Component ROLLBACK_ENDER_CHEST_LORE = noItalic(Component.text("View or restore their ender chest.", NamedTextColor.WHITE));

    public static final Component ROLLBACK_RESTORE_ENDER_CHEST_ITEM = noItalic(Component.text("Restore Ender Chest", NamedTextColor.RED, TextDecoration.BOLD));
    public static final Component ROLLBACK_RESTORE_ENDER_CHEST_LORE = noItalic(Component.text("Replaces their ender chest with this backup.", NamedTextColor.WHITE));

    public static final Component ROLLBACK_HEALTH_ITEM = noItalic(Component.text("Restore Health & Hunger", CUSTOM, TextDecoration.BOLD));
    public static final Component ROLLBACK_XP_ITEM = noItalic(Component.text("Restore XP", CUSTOM, TextDecoration.BOLD));

    public static final Component ROLLBACK_NEEDS_ONLINE = noItalic(Component.text("They need to be online.", NamedTextColor.GRAY));

    // Shulker boxes

    public static Component rollbackShulkerName(String name) {
        return noItalic(Component.text(name, CUSTOM, TextDecoration.BOLD));
    }

    public static Component rollbackShulkerLore(String text) {
        return noItalic(Component.text(text, NamedTextColor.WHITE));
    }

    public static final Component ROLLBACK_EXPORTED = info("Exported this backup to ", "shulker boxes", ". Check your inventory!");
    public static final Component ROLLBACK_EXPORTED_DROPPED = info("Your inventory was full, so some ", "shulker boxes", " were dropped at your feet.");
    public static final Component ROLLBACK_NOTHING_TO_EXPORT = error("This backup has no items.");

    // Confirm dialogs

    public static final Component ROLLBACK_OVERWRITE_TITLE = Component.text("Overwrite Inventory", NamedTextColor.RED, TextDecoration.BOLD);
    public static final Component ROLLBACK_ENDER_CHEST_TITLE = Component.text("Restore Ender Chest", NamedTextColor.RED, TextDecoration.BOLD);
    public static final Component ROLLBACK_CONFIRM = Component.text("Restore", NamedTextColor.RED);
    public static final Component ROLLBACK_CANCEL = Component.text("Cancel", NamedTextColor.WHITE);

    public static Component rollbackConfirmBody(String what, String player, String time) {
        return Component.text()
                .append(Component.text("This replaces ", NamedTextColor.WHITE))
                .append(Component.text(player, CUSTOM))
                .append(Component.text("'s " + what + " with the backup from ", NamedTextColor.WHITE))
                .append(Component.text(time, CUSTOM))
                .append(Component.text(".", NamedTextColor.WHITE))
                .append(Component.newline()).append(Component.newline())
                .append(Component.text("What they have now is lost. Restore it?", NamedTextColor.RED))
                .build();
    }

    // Results

    public static Component rollbackRestored(String what, String player) {
        return info("Restored ", player, "'s " + what + " from the backup.");
    }

    public static Component rollbackRestoredPlayer(String what, String staff) {
        return info("Your " + what + " was restored from a backup by ", staff, ".");
    }

    public static Component rollbackXpRestored(String player, int level) {
        return info("Set " + player + "'s XP to level ", String.valueOf(level), ".");
    }

    public static Component rollbackXpRestoredPlayer(String staff, int level) {
        return info("Your XP was restored to level ", String.valueOf(level), " by " + staff + ".");
    }

    public static Component rollbackNotOnline(String player) {
        return error(player + " needs to be online for that.");
    }

    public static Component rollbackInvalidWorld(String world) {
        return error("The world " + world + " isn't loaded on this server.");
    }

    public static final Component ROLLBACK_TELEPORTED = info("Teleported to where this ", "backup", " was taken.");

    // Force backup

    public static Component rollbackForceSaved(String player) {
        return info("Saved a backup of ", player, "'s inventory.");
    }

    public static final Component ROLLBACK_FORCE_SAVED_ALL = info("Saved a backup of every ", "online player", "'s inventory.");

    public static Component rollbackForceFailed(String player) {
        return error("Could not save a backup of " + player + "'s inventory.");
    }

    public static Component rollbackForceSkipped(String player) {
        return error(player + "'s inventory is empty, so it wasn't saved (save-empty-inventories is off).");
    }

    private Messages() {
    }
}
