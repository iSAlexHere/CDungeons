package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.database.DatabaseManager.PlayerData;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manager for player leveling and XP
 */
public class LevelingManager {

    private final CelestialDungeons plugin;
    private final Map<UUID, PlayerData> playerDataCache;
    private int maxLevel;
    private double baseXpPerLevel;
    private double xpMultiplier;

    public LevelingManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.playerDataCache = new HashMap<>();
    }

    /**
     * Load leveling data
     */
    public void load() {
        this.maxLevel = plugin.getConfigManager().getMainConfig().getInt("leveling.max-level", 100);
        this.baseXpPerLevel = plugin.getConfigManager().getMainConfig().getDouble("leveling.base-xp-per-level", 100);
        this.xpMultiplier = plugin.getConfigManager().getMainConfig().getDouble("leveling.xp-multiplier", 1.5);

        Logger.debug("LevelingManager loaded (Max Level: " + maxLevel + ")");
    }

    /**
     * Reload leveling data
     */
    public void reload() {
        load();
        Logger.debug("LevelingManager reloaded");
    }

    /**
     * Get player data
     */
    public PlayerData getPlayerData(UUID playerId) {
        if (!playerDataCache.containsKey(playerId)) {
            PlayerData data = plugin.getDatabaseManager().loadPlayerData(playerId);
            playerDataCache.put(playerId, data);
        }
        return playerDataCache.get(playerId);
    }

    /**
     * Get player level
     */
    public int getLevel(UUID playerId) {
        return getPlayerData(playerId).getLevel();
    }

    /**
     * Get player XP
     */
    public double getXP(UUID playerId) {
        return getPlayerData(playerId).getXp();
    }

    /**
     * Set player level
     */
    public void setLevel(UUID playerId, int level) {
        PlayerData data = getPlayerData(playerId);
        data.setLevel(Math.min(level, maxLevel));
        plugin.getDatabaseManager().savePlayerData(data);
    }

    /**
     * Set player XP
     */
    public void setXP(UUID playerId, double xp) {
        PlayerData data = getPlayerData(playerId);
        data.setXp(xp);
        plugin.getDatabaseManager().savePlayerData(data);
    }

    /**
     * Add XP to player
     */
    public void addXP(Player player, double amount) {
        UUID playerId = player.getUniqueId();
        PlayerData data = getPlayerData(playerId);

        int currentLevel = data.getLevel();
        double currentXP = data.getXp();
        double requiredXP = getRequiredXP(currentLevel);

        // Apply booster multiplier
        if (plugin.getBoosterManager() != null) {
            amount *= plugin.getBoosterManager().getXPMultiplier(playerId);
        }

        currentXP += amount;

        // Check for level up
        while (currentXP >= requiredXP && currentLevel < maxLevel) {
            currentXP -= requiredXP;
            currentLevel++;

            // Level up message
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("level", String.valueOf(currentLevel));
            MessageUtil.send(player, "leveling.level-up", placeholders);

            requiredXP = getRequiredXP(currentLevel);
        }

        // Update data
        data.setLevel(currentLevel);
        data.setXp(currentXP);
        plugin.getDatabaseManager().savePlayerData(data);

        // Update XP bar
        if (plugin.getXpBarManager() != null) {
            plugin.getXpBarManager().updateXPBar(player);
        }
    }

    /**
     * Remove XP from player
     */
    public void removeXP(UUID playerId, double amount) {
        PlayerData data = getPlayerData(playerId);
        double currentXP = data.getXp();
        data.setXp(Math.max(0, currentXP - amount));
        plugin.getDatabaseManager().savePlayerData(data);
    }

    /**
     * Calculate required XP for a level
     */
    public double getRequiredXP(int level) {
        return Math.pow(level, 2) * baseXpPerLevel * xpMultiplier;
    }

    /**
     * Get XP progress percentage
     */
    public double getXPProgress(UUID playerId) {
        PlayerData data = getPlayerData(playerId);
        double currentXP = data.getXp();
        double requiredXP = getRequiredXP(data.getLevel());
        return (currentXP / requiredXP) * 100;
    }

    /**
     * Get max level
     */
    public int getMaxLevel() {
        return maxLevel;
    }

    /**
     * Check if player is max level
     */
    public boolean isMaxLevel(UUID playerId) {
        return getLevel(playerId) >= maxLevel;
    }

    /**
     * Clear player cache
     */
    public void clearCache(UUID playerId) {
        playerDataCache.remove(playerId);
    }
}
