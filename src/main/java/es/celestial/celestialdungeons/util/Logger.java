package es.celestial.celestialdungeons.util;

import org.bukkit.Bukkit;

/**
 * Logging utility for CelestialDungeons
 * Provides colored console output and debug mode support
 */
public class Logger {

    private static final String PREFIX = "[CelestialDungeons] ";
    private static boolean debugMode = false;

    /**
     * Set debug mode
     */
    public static void setDebugMode(boolean debug) {
        debugMode = debug;
    }

    /**
     * Check if debug mode is enabled
     */
    public static boolean isDebugMode() {
        return debugMode;
    }

    /**
     * Log info message
     */
    public static void info(String message) {
        Bukkit.getConsoleSender().sendMessage(PREFIX + "§a" + message);
    }

    /**
     * Log warning message
     */
    public static void warn(String message) {
        Bukkit.getConsoleSender().sendMessage(PREFIX + "§e⚠ " + message);
    }

    /**
     * Log error message
     */
    public static void error(String message) {
        Bukkit.getConsoleSender().sendMessage(PREFIX + "§c✖ " + message);
    }

    /**
     * Log debug message (only if debug mode is enabled)
     */
    public static void debug(String message) {
        if (debugMode) {
            Bukkit.getConsoleSender().sendMessage(PREFIX + "§7[DEBUG] " + message);
        }
    }

    /**
     * Log success message
     */
    public static void success(String message) {
        Bukkit.getConsoleSender().sendMessage(PREFIX + "§a✓ " + message);
    }

    /**
     * Log formatted message
     */
    public static void log(String prefix, String message) {
        Bukkit.getConsoleSender().sendMessage(PREFIX + prefix + message);
    }
}
