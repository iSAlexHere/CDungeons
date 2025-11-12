package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Manager for player actions and cooldowns
 */
public class ActionManager {

    private final CelestialDungeons plugin;
    private final Map<UUID, Map<String, Long>> cooldowns;
    private final Map<UUID, String> lastActions;

    public ActionManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.cooldowns = new HashMap<>();
        this.lastActions = new HashMap<>();
    }

    /**
     * Load action data
     */
    public void load() {
        Logger.debug("ActionManager loaded");
    }

    /**
     * Reload action data
     */
    public void reload() {
        Logger.debug("ActionManager reloaded");
    }

    /**
     * Set cooldown for an action
     */
    public void setCooldown(UUID playerId, String action, long durationMillis) {
        if (!cooldowns.containsKey(playerId)) {
            cooldowns.put(playerId, new HashMap<>());
        }

        long expireTime = System.currentTimeMillis() + durationMillis;
        cooldowns.get(playerId).put(action, expireTime);
    }

    /**
     * Check if action is on cooldown
     */
    public boolean isOnCooldown(UUID playerId, String action) {
        if (!cooldowns.containsKey(playerId)) {
            return false;
        }

        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (!playerCooldowns.containsKey(action)) {
            return false;
        }

        long expireTime = playerCooldowns.get(action);
        if (System.currentTimeMillis() >= expireTime) {
            playerCooldowns.remove(action);
            return false;
        }

        return true;
    }

    /**
     * Get remaining cooldown time in seconds
     */
    public long getRemainingCooldown(UUID playerId, String action) {
        if (!isOnCooldown(playerId, action)) {
            return 0;
        }

        long expireTime = cooldowns.get(playerId).get(action);
        return (expireTime - System.currentTimeMillis()) / 1000;
    }

    /**
     * Clear cooldown for an action
     */
    public void clearCooldown(UUID playerId, String action) {
        if (cooldowns.containsKey(playerId)) {
            cooldowns.get(playerId).remove(action);
        }
    }

    /**
     * Clear all cooldowns for a player
     */
    public void clearAllCooldowns(UUID playerId) {
        cooldowns.remove(playerId);
    }

    /**
     * Set last action for a player
     */
    public void setLastAction(UUID playerId, String action) {
        lastActions.put(playerId, action);
    }

    /**
     * Get last action for a player
     */
    public String getLastAction(UUID playerId) {
        return lastActions.get(playerId);
    }

    /**
     * Clear last action for a player
     */
    public void clearLastAction(UUID playerId) {
        lastActions.remove(playerId);
    }
}
