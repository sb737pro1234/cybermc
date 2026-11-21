package me.sbpro.cybereconomyplus.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Formats and parses Vault money amounts. Parsing accepts commas and k/m/b/t suffixes (e.g. 2.5k, 1,000, 3m). */
public final class MoneyFormat {

    private static final ThreadLocal<DecimalFormat> FORMAT = ThreadLocal.withInitial(() ->
            new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)));

    private static final ThreadLocal<DecimalFormat> RAW = ThreadLocal.withInitial(() ->
            new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)));

    private MoneyFormat() {}

    /** 1234.5 -> "$1,234.5" */
    public static String format(double amount) {
        return "$" + FORMAT.get().format(amount);
    }

    /** 1234.5 -> "$1234.5" (AxTrade's raw number mode, used in trades). */
    public static String raw(double amount) {
        return "$" + RAW.get().format(amount);
    }

    /** Returns null if the input isn't a positive, finite number. Amounts are rounded to 2 decimal places. */
    public static Double parse(String input) {
        if (input == null) return null;

        String value = input.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("$", "");
        if (value.isEmpty()) return null;

        double multiplier = switch (value.charAt(value.length() - 1)) {
            case 'k' -> 1_000D;
            case 'm' -> 1_000_000D;
            case 'b' -> 1_000_000_000D;
            case 't' -> 1_000_000_000_000D;
            default -> 1D;
        };
        if (multiplier != 1D) value = value.substring(0, value.length() - 1);

        try {
            double amount = Double.parseDouble(value) * multiplier;
            if (Double.isNaN(amount) || Double.isInfinite(amount)) return null;

            amount = Math.round(amount * 100D) / 100D;
            return amount > 0 ? amount : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
