package es.celestial.celestialdungeons.iapi;

import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Interface for Leveling API
 */
public interface ICelestialDungeonsLevelingAPI {

    /**
     * Get player level
     */
    int getPlayerLevel(UUID playerId);

    /**
     * Get player XP
     */
    double getPlayerXP(UUID playerId);

    /**
     * Add XP to player
     */
    void addXP(Player player, double amount);

    /**
     * Remove XP from player
     */
    void removeXP(UUID playerId, double amount);

    /**
     * Set player level
     */
    void setPlayerLevel(UUID playerId, int level);

    /**
     * Set player XP
     */
    void setPlayerXP(UUID playerId, double xp);

    /**
     * Get required XP for a level
     */
    double getRequiredXP(int level);

    /**
     * Get XP progress percentage
     */
    double getXPProgress(UUID playerId);

    /**
     * Check if player is max level
     */
    boolean isMaxLevel(UUID playerId);
}
