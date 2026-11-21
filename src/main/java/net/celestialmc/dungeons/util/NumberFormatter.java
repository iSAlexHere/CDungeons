package net.celestialmc.dungeons.util;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/** Short number formatting (1.2K, 3.4M, 5B, 1.1T, 2Qa...) and the reverse parsing for commands/configs. */
public final class NumberFormatter {

    private static final List<String> DEFAULT_SUFFIXES = List.of("", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc",
            "UDc", "DDc", "TDc", "QaDc", "QiDc", "SxDc", "SpDc", "OcDc", "NoDc", "Vg");

    private static volatile String[] suffixes = DEFAULT_SUFFIXES.toArray(new String[0]);
    private static volatile int decimals = 2;

    private NumberFormatter() {
    }

    /** @param configured suffixes for 10^3, 10^6, ... (the empty "units" suffix is added automatically) */
    public static void configure(List<String> configured, int decimalPlaces) {
        if (configured == null || configured.isEmpty()) {
            suffixes = DEFAULT_SUFFIXES.toArray(new String[0]);
        } else {
            String[] array = new String[configured.size() + 1];
            array[0] = "";
            for (int i = 0; i < configured.size(); i++) array[i + 1] = configured.get(i);
            suffixes = array;
        }
        decimals = Math.max(0, Math.min(4, decimalPlaces));
    }

    private static DecimalFormat decimalFormat(int places) {
        DecimalFormat format = new DecimalFormat(places == 0 ? "0" : "0." + "#".repeat(places), DecimalFormatSymbols.getInstance(Locale.US));
        // Round down so a balance never displays as more than the player actually has.
        format.setRoundingMode(RoundingMode.DOWN);
        return format;
    }

    public static String format(double value) {
        if (Double.isNaN(value)) return "0";
        if (Double.isInfinite(value)) return value > 0 ? "∞" : "-∞";
        if (value < 0) return "-" + format(-value);
        if (value < 1000) return decimalFormat(decimals).format(value);
        String[] table = suffixes;
        int index = (int) Math.floor(Math.log10(value) / 3);
        if (index >= table.length) {
            return new DecimalFormat("0.##E0", DecimalFormatSymbols.getInstance(Locale.US)).format(value).toLowerCase(Locale.ROOT);
        }
        double scaled = value / Math.pow(1000, index);
        // Guard against floating point putting us on the wrong side of a boundary (e.g. 999999.9999 or log10 jitter).
        if (scaled >= 1000 && index + 1 < table.length) {
            scaled /= 1000;
            index++;
        } else if (scaled < 1 && index > 0) {
            scaled *= 1000;
            index--;
        }
        return decimalFormat(decimals).format(scaled) + table[index];
    }

    /** Full number with thousands separators: 1,234,567. */
    public static String commas(double value) {
        return String.format(Locale.US, "%,.0f", Math.floor(value));
    }

    /**
     * Parses "1500", "1.5K", "2m", "1e9"... using the configured suffixes (case-insensitive).
     *
     * @return the value, or NaN if the input is not a valid number
     */
    public static double parse(String input) {
        if (input == null) return Double.NaN;
        String text = input.trim().replace(",", "").replace("_", "");
        if (text.isEmpty()) return Double.NaN;
        try {
            double plain = Double.parseDouble(text);
            return Double.isFinite(plain) ? plain : Double.NaN;
        } catch (NumberFormatException ignored) {
            // fall through to suffix parsing
        }
        String[] table = suffixes;
        // Longest suffix first so "QaDc" is not mistaken for "Dc".
        int best = -1;
        for (int i = 1; i < table.length; i++) {
            String suffix = table[i];
            if (suffix.isEmpty() || text.length() <= suffix.length()) continue;
            if (text.regionMatches(true, text.length() - suffix.length(), suffix, 0, suffix.length())
                    && (best == -1 || suffix.length() > table[best].length())) {
                best = i;
            }
        }
        if (best == -1) return Double.NaN;
        try {
            double number = Double.parseDouble(text.substring(0, text.length() - table[best].length()));
            double result = number * Math.pow(1000, best);
            return Double.isFinite(result) ? result : Double.NaN;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
