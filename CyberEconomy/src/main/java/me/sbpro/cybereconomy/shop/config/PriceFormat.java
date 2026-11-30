package me.sbpro.cybereconomy.shop.config;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/** Formats shop prices with the config's currency-format, locale and abbreviations (5,420 -> 5.4k). */
public final class PriceFormat {

    private final DecimalFormat currency;
    private final DecimalFormat ungrouped;
    private final DecimalFormat abbreviated;
    private final boolean abbreviate;
    private final List<String> suffixes;

    public PriceFormat(String pattern, String localeTag, boolean abbreviate, List<String> suffixes) {
        Locale locale = Locale.forLanguageTag(localeTag == null ? "en-US" : localeTag);
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(locale);

        DecimalFormat format;
        try {
            format = new DecimalFormat(pattern == null ? "#,##0" : pattern, symbols);
        } catch (IllegalArgumentException exception) {
            format = new DecimalFormat("#,##0", symbols);
        }
        this.currency = format;
        this.ungrouped = (DecimalFormat) format.clone();
        this.ungrouped.setGroupingUsed(false);

        this.abbreviated = new DecimalFormat("0.#", symbols);
        this.abbreviated.setRoundingMode(RoundingMode.DOWN);

        this.abbreviate = abbreviate && !suffixes.isEmpty();
        this.suffixes = List.copyOf(suffixes);
    }

    public String number(double value) {
        return number(value, true);
    }

    /** Like {@link #number(double)}, but "1200" instead of "1,200" when {@code grouping} is false. */
    public synchronized String number(double value, boolean grouping) {
        if (!abbreviate || Math.abs(value) < 1000D) return (grouping ? currency : ungrouped).format(value);

        double shortened = value;
        int index = -1;
        while (Math.abs(shortened) >= 1000D && index < suffixes.size() - 1) {
            shortened /= 1000D;
            index++;
        }
        return abbreviated.format(shortened) + suffixes.get(index);
    }
}
