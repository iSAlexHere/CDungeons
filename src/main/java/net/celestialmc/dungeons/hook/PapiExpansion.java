package net.celestialmc.dungeons.hook;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

/**
 * %cdungeons_&lt;key&gt;% - same keys as the internal {key} placeholders (see README).
 * Values that are MiniMessage in configs (zone names, yes/no words) are returned as plain text.
 */
public final class PapiExpansion extends PlaceholderExpansion {

    private final CelestialDungeons plugin;

    PapiExpansion(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "cdungeons";
    }

    @Override
    public @NotNull String getAuthor() {
        return "CelestialMC";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true; // registered by the plugin itself: survive /papi reload
    }

    @Override
    public String onRequest(OfflinePlayer offline, @NotNull String params) {
        String key = params.toLowerCase(java.util.Locale.ROOT);
        PlayerData data = offline == null ? null : plugin.data().get(offline.getUniqueId());
        String value = plugin.placeholders().value(key, data, offline == null ? null : offline.getPlayer());
        if (value == null) return data == null && !key.startsWith("top_") ? "" : null;
        return value.indexOf('<') == -1 ? value : Text.plain(value);
    }
}
