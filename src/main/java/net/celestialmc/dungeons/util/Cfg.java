package net.celestialmc.dungeons.util;

import org.bukkit.configuration.ConfigurationSection;

import java.util.logging.Logger;

/** Config reading helpers. */
public final class Cfg {

    private Cfg() {
    }

    /** Reads a number that may be written as a plain number or with a suffix ("2.5M"). */
    public static double num(ConfigurationSection section, String path, double def) {
        if (section == null) return def;
        Object value = section.get(path);
        if (value instanceof Number number) return number.doubleValue();
        if (value instanceof String string) {
            double parsed = NumberFormatter.parse(string);
            return Double.isNaN(parsed) ? def : parsed;
        }
        return def;
    }

    /** Parses a formula from config, falling back (with a console warning) when it is missing or invalid. */
    public static Formula formula(ConfigurationSection section, String path, String fallback, Logger logger) {
        Object raw = section == null ? null : section.get(path);
        String expression = raw == null ? fallback : String.valueOf(raw);
        try {
            return Formula.parse(expression);
        } catch (IllegalArgumentException e) {
            logger.warning("Invalid formula at '" + (section == null ? "" : section.getCurrentPath() + ".") + path + "': "
                    + e.getMessage() + " - using '" + fallback + "'");
            return Formula.parse(fallback);
        }
    }
}
