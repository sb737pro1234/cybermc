package me.sbpro.dimensionlock.menu;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import me.sbpro.dimensionlock.Messages;
import me.sbpro.dimensionlock.SBProDimensionLock;
import me.sbpro.dimensionlock.dimension.Dimension;
import me.sbpro.dimensionlock.util.Times;

/**
 * Picks when a dimension unlocks (UK time) — 36 slots: preview (4), day (10), month (11), year (12),
 * hour (15), minute (16), back (27), confirm (31). Each field opens a {@link PickerMenu}.
 */
public final class UnlockTimeMenu extends Menu {

    private static final int PREVIEW = 4, DAY = 10, MONTH = 11, YEAR = 12, HOUR = 15, MINUTE = 16, BACK = 27, CONFIRM = 31;

    private static final Material DAY_ICON = Material.PAPER, MONTH_ICON = Material.BOOK, YEAR_ICON = Material.BOOKSHELF,
            HOUR_ICON = Material.CLOCK, MINUTE_ICON = Material.COMPASS;

    private static final int YEARS_AHEAD = 4;

    private final Dimension dimension;
    /** The time being edited, in UK time. */
    private LocalDateTime draft;

    public UnlockTimeMenu(SBProDimensionLock plugin, Dimension dimension) {
        super(plugin, 36, Messages.timeTitle(dimension));
        this.dimension = dimension;

        // Start from the current timer, or this time tomorrow (on the hour)
        Instant current = plugin.dimensions().unlockAt(dimension);
        this.draft = current != null
                ? LocalDateTime.ofInstant(current, Times.ZONE).truncatedTo(ChronoUnit.MINUTES)
                : LocalDateTime.now(Times.ZONE).plusDays(1).truncatedTo(ChronoUnit.HOURS);
    }

    @Override
    public boolean liveRefresh() {
        return true;
    }

    private Instant draftInstant() {
        return draft.atZone(Times.ZONE).toInstant();
    }

    private static String monthName(Month month) {
        return month.getDisplayName(TextStyle.FULL, Locale.UK);
    }

    @Override
    public void render(Player viewer) {
        fill();
        inventory.setItem(PREVIEW, item(Material.CLOCK, Messages.PREVIEW_NAME, Messages.previewLore(draftInstant())));

        inventory.setItem(DAY, item(DAY_ICON, Messages.fieldName("Day", String.valueOf(draft.getDayOfMonth())), Messages.fieldLore("day")));
        inventory.setItem(MONTH, item(MONTH_ICON, Messages.fieldName("Month", monthName(draft.getMonth())), Messages.fieldLore("month")));
        inventory.setItem(YEAR, item(YEAR_ICON, Messages.fieldName("Year", String.valueOf(draft.getYear())), Messages.fieldLore("year")));
        inventory.setItem(HOUR, item(HOUR_ICON, Messages.fieldName("Hour", String.format("%02d", draft.getHour())), Messages.fieldLore("hour")));
        inventory.setItem(MINUTE, item(MINUTE_ICON, Messages.fieldName("Minute", String.format("%02d", draft.getMinute())), Messages.fieldLore("minute")));

        inventory.setItem(BACK, item(Material.ARROW, Messages.BACK_NAME, List.of()));
        inventory.setItem(CONFIRM, item(Material.LIME_CONCRETE, Messages.CONFIRM_NAME,
                Messages.confirmLore(plugin.dimensions().isLocked(dimension))));
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        switch (slot) {
            case DAY -> pick(player, "day", DAY_ICON, dayOptions(), day -> draft = draft.withDayOfMonth(day));
            // withMonth/withYear clamp the day (e.g. 31 Jan -> 28 Feb)
            case MONTH -> pick(player, "month", MONTH_ICON, monthOptions(), month -> draft = draft.withMonth(month));
            case YEAR -> pick(player, "year", YEAR_ICON, yearOptions(), year -> draft = draft.withYear(year));
            case HOUR -> pick(player, "hour", HOUR_ICON, hourOptions(), hour -> draft = draft.withHour(hour));
            case MINUTE -> pick(player, "minute", MINUTE_ICON, minuteOptions(), minute -> draft = draft.withMinute(minute));
            case BACK -> {
                player.playSound(Messages.SOUND_CLICK);
                later(() -> new DimensionMenu(plugin, dimension).open(player));
            }
            case CONFIRM -> confirm(player);
            default -> {}
        }
    }

    private void confirm(Player player) {
        Instant at = draftInstant();
        if (!at.isAfter(Instant.now())) {
            player.sendMessage(Messages.TIME_IN_PAST);
            player.playSound(Messages.SOUND_DENY);
            return;
        }

        plugin.dimensions().setUnlockTime(dimension, at);
        player.sendMessage(Messages.timerSet(dimension, at));
        player.playSound(Messages.SOUND_CLICK);
        later(() -> new DimensionMenu(plugin, dimension).open(player));
    }

    private void pick(Player player, String field, Material icon, List<PickerMenu.Option> options, IntConsumer onPick) {
        player.playSound(Messages.SOUND_CLICK);
        later(() -> new PickerMenu(plugin, this, field, icon, options, onPick).open(player));
    }

    // ------------------------------------------------------------ Options

    private List<PickerMenu.Option> dayOptions() {
        int length = draft.toLocalDate().lengthOfMonth();
        List<PickerMenu.Option> options = new ArrayList<>();
        for (int day = 1; day <= 31; day++) {
            options.add(new PickerMenu.Option(String.valueOf(day), day, day == draft.getDayOfMonth(), day <= length));
        }
        return options;
    }

    private List<PickerMenu.Option> monthOptions() {
        List<PickerMenu.Option> options = new ArrayList<>();
        for (Month month : Month.values()) {
            options.add(new PickerMenu.Option(monthName(month), month.getValue(), month == draft.getMonth(), true));
        }
        return options;
    }

    private List<PickerMenu.Option> yearOptions() {
        int now = LocalDateTime.now(Times.ZONE).getYear();
        List<PickerMenu.Option> options = new ArrayList<>();
        for (int year = now; year <= now + YEARS_AHEAD; year++) {
            options.add(new PickerMenu.Option(String.valueOf(year), year, year == draft.getYear(), true));
        }
        return options;
    }

    private List<PickerMenu.Option> hourOptions() {
        List<PickerMenu.Option> options = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            options.add(new PickerMenu.Option(String.format("%02d:%02d", hour, draft.getMinute()), hour, hour == draft.getHour(), true));
        }
        return options;
    }

    /** Every 5 minutes (60 wouldn't fit in a chest). */
    private List<PickerMenu.Option> minuteOptions() {
        List<PickerMenu.Option> options = new ArrayList<>();
        for (int minute = 0; minute < 60; minute += 5) {
            options.add(new PickerMenu.Option(String.format("%02d:%02d", draft.getHour(), minute), minute, minute == draft.getMinute(), true));
        }
        return options;
    }
}
