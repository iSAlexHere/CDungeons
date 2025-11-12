package es.celestial.celestialdungeons.placeholder;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.database.DatabaseManager.PlayerData;
import es.celestial.celestialdungeons.model.ZoneSession;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * PlaceholderAPI expansion for CelestialDungeons
 *
 * Placeholders:
 * - %celestialDungeons_level% - Player level
 * - %celestialDungeons_xp% - Player XP
 * - %celestialDungeons_xp_progress% - XP progress percentage
 * - %celestialDungeons_currency_<type>% - Player currency amount
 * - %celestialDungeons_zone% - Current zone name
 * - %celestialDungeons_zone_stage% - Current stage in zone
 * - %celestialDungeons_in_zone% - Whether player is in zone (true/false)
 */
public class CelestialDungeonsExpansion extends PlaceholderExpansion {

    private final CelestialDungeons plugin;

    public CelestialDungeonsExpansion(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    @NotNull
    public String getIdentifier() {
        return "CelestialDungeons";
    }

    @Override
    @NotNull
    public String getAuthor() {
        return plugin.getDescription().getAuthors().toString();
    }

    @Override
    @NotNull
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) {
            return "";
        }

        // Level placeholders
        if (params.equals("level")) {
            return String.valueOf(plugin.getLevelingManager().getLevel(player.getUniqueId()));
        }

        if (params.equals("xp")) {
            return String.valueOf((int) plugin.getLevelingManager().getXP(player.getUniqueId()));
        }

        if (params.equals("xp_progress")) {
            return String.format("%.1f", plugin.getLevelingManager().getXPProgress(player.getUniqueId()));
        }

        if (params.equals("xp_required")) {
            int level = plugin.getLevelingManager().getLevel(player.getUniqueId());
            return String.valueOf((int) plugin.getLevelingManager().getRequiredXP(level));
        }

        if (params.equals("max_level")) {
            return plugin.getLevelingManager().isMaxLevel(player.getUniqueId()) ? "Yes" : "No";
        }

        // Currency placeholders
        if (params.startsWith("currency_")) {
            String currencyType = params.substring(9);
            double amount = plugin.getCurrencyManager().getCurrency(player.getUniqueId(), currencyType);
            return String.valueOf((int) amount);
        }

        // Zone placeholders
        if (params.equals("zone")) {
            ZoneSession session = plugin.getZoneManager().getPlayerSession(player.getUniqueId());
            return session != null ? session.getZone().getDisplayName() : "None";
        }

        if (params.equals("zone_id")) {
            ZoneSession session = plugin.getZoneManager().getPlayerSession(player.getUniqueId());
            return session != null ? session.getZone().getId() : "none";
        }

        if (params.equals("zone_stage")) {
            ZoneSession session = plugin.getZoneManager().getPlayerSession(player.getUniqueId());
            return session != null ? String.valueOf(session.getCurrentStage() + 1) : "0";
        }

        if (params.equals("in_zone")) {
            return plugin.getZoneManager().isInZone(player.getUniqueId()) ? "Yes" : "No";
        }

        // Booster placeholders
        if (params.equals("xp_multiplier")) {
            return String.format("%.1fx", plugin.getBoosterManager().getXPMultiplier(player.getUniqueId()));
        }

        if (params.equals("damage_multiplier")) {
            return String.format("%.1fx", plugin.getBoosterManager().getDamageMultiplier(player.getUniqueId()));
        }

        if (params.equals("currency_multiplier")) {
            return String.format("%.1fx", plugin.getBoosterManager().getCurrencyMultiplier(player.getUniqueId()));
        }

        // Enchantment placeholders
        if (params.startsWith("enchant_")) {
            String enchantId = params.substring(8);
            int level = plugin.getEnchantManager().getEnchantLevel(player.getUniqueId(), enchantId);
            return String.valueOf(level);
        }

        // Sword placeholders
        if (params.equals("sword_damage")) {
            double damage = plugin.getSwordManager().getPlayerSwordDamage(player);
            return String.valueOf((int) damage);
        }

        return null;
    }
}
