package net.celestialmc.dungeons.hook;

import net.celestialmc.dungeons.CelestialDungeons;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Soft-dependency guard. Nothing outside this package references PlaceholderAPI classes, and this
 * class only touches them after checking the plugin is present, so the core runs fine without it.
 */
public final class PapiHook {

    private static boolean enabled;

    private PapiHook() {
    }

    public static void init(CelestialDungeons plugin) {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) return;
        try {
            new PapiExpansion(plugin).register();
            enabled = true;
            plugin.getLogger().info("Hooked into PlaceholderAPI (%cdungeons_...%).");
        } catch (Throwable t) {
            plugin.getLogger().warning("Could not hook into PlaceholderAPI: " + t);
        }
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void shutdown() {
        enabled = false;
    }

    /** Resolves %placeholders% of other plugins inside our own configurable texts. */
    public static String apply(Player player, String text) {
        if (!enabled) return text;
        try {
            return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, text);
        } catch (Throwable t) {
            return text;
        }
    }
}
