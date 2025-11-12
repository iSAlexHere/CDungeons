package es.celestial.celestialdungeons.iapi;

import es.celestial.celestialdungeons.manager.BoosterManager.Booster;
import es.celestial.celestialdungeons.manager.BoosterManager.BoosterType;

import java.util.Map;
import java.util.UUID;

/**
 * Interface for Boosters API
 */
public interface ICelestialDungeonsBoostersAPI {

    /**
     * Activate a booster for a player
     */
    void activateBooster(UUID playerId, BoosterType type, double multiplier, long durationSeconds);

    /**
     * Remove a booster from a player
     */
    void removeBooster(UUID playerId, BoosterType type);

    /**
     * Get XP multiplier for player
     */
    double getXPMultiplier(UUID playerId);

    /**
     * Get damage multiplier for player
     */
    double getDamageMultiplier(UUID playerId);

    /**
     * Get currency multiplier for player
     */
    double getCurrencyMultiplier(UUID playerId);

    /**
     * Get drop rate multiplier for player
     */
    double getDropRateMultiplier(UUID playerId);

    /**
     * Get all active boosters for a player
     */
    Map<BoosterType, Booster> getActiveBoosters(UUID playerId);

    /**
     * Check if player has a booster active
     */
    boolean hasBooster(UUID playerId, BoosterType type);
}
