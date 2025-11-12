package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manager for player crystals
 */
public class CrystalManager {

    private final CelestialDungeons plugin;
    private final Map<UUID, Map<String, Integer>> playerCrystals;

    public CrystalManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.playerCrystals = new HashMap<>();
    }

    /**
     * Load crystal data
     */
    public void load() {
        Logger.debug("CrystalManager loaded");
    }

    /**
     * Reload crystal data
     */
    public void reload() {
        Logger.debug("CrystalManager reloaded");
    }

    /**
     * Get player crystal amount
     */
    public int getCrystals(UUID playerId, String crystalType) {
        if (!playerCrystals.containsKey(playerId)) {
            playerCrystals.put(playerId, new HashMap<>());
        }
        return playerCrystals.get(playerId).getOrDefault(crystalType, 0);
    }

    /**
     * Set player crystal amount
     */
    public void setCrystals(UUID playerId, String crystalType, int amount) {
        if (!playerCrystals.containsKey(playerId)) {
            playerCrystals.put(playerId, new HashMap<>());
        }
        playerCrystals.get(playerId).put(crystalType, amount);
    }

    /**
     * Add crystals to player
     */
    public void addCrystals(UUID playerId, String crystalType, int amount) {
        int current = getCrystals(playerId, crystalType);
        setCrystals(playerId, crystalType, current + amount);
    }

    /**
     * Remove crystals from player
     */
    public boolean removeCrystals(UUID playerId, String crystalType, int amount) {
        int current = getCrystals(playerId, crystalType);
        if (current < amount) {
            return false;
        }
        setCrystals(playerId, crystalType, current - amount);
        return true;
    }

    /**
     * Check if player has enough crystals
     */
    public boolean hasCrystals(UUID playerId, String crystalType, int amount) {
        return getCrystals(playerId, crystalType) >= amount;
    }

    /**
     * Get all crystals for a player
     */
    public Map<String, Integer> getAllCrystals(UUID playerId) {
        if (!playerCrystals.containsKey(playerId)) {
            playerCrystals.put(playerId, new HashMap<>());
        }
        return playerCrystals.get(playerId);
    }

    /**
     * Clear player cache
     */
    public void clearCache(UUID playerId) {
        playerCrystals.remove(playerId);
    }
}
