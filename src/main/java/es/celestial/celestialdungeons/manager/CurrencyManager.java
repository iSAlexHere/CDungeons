package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manager for player currencies
 */
public class CurrencyManager {

    private final CelestialDungeons plugin;
    private final Map<UUID, Map<String, Double>> playerCurrencies;

    public CurrencyManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.playerCurrencies = new HashMap<>();
    }

    /**
     * Load currency data
     */
    public void load() {
        Logger.debug("CurrencyManager loaded");
    }

    /**
     * Reload currency data
     */
    public void reload() {
        Logger.debug("CurrencyManager reloaded");
    }

    /**
     * Get player currency amount
     */
    public double getCurrency(UUID playerId, String currencyType) {
        if (!playerCurrencies.containsKey(playerId)) {
            loadPlayerCurrency(playerId, currencyType);
        }

        Map<String, Double> currencies = playerCurrencies.get(playerId);
        return currencies.getOrDefault(currencyType, 0.0);
    }

    /**
     * Set player currency amount
     */
    public void setCurrency(UUID playerId, String currencyType, double amount) {
        if (!playerCurrencies.containsKey(playerId)) {
            playerCurrencies.put(playerId, new HashMap<>());
        }

        playerCurrencies.get(playerId).put(currencyType, amount);
        plugin.getDatabaseManager().saveCurrency(playerId, currencyType, amount);
    }

    /**
     * Add currency to player
     */
    public void addCurrency(UUID playerId, String currencyType, double amount) {
        double current = getCurrency(playerId, currencyType);
        setCurrency(playerId, currencyType, current + amount);
    }

    /**
     * Remove currency from player
     */
    public boolean removeCurrency(UUID playerId, String currencyType, double amount) {
        double current = getCurrency(playerId, currencyType);

        if (current < amount) {
            return false;
        }

        setCurrency(playerId, currencyType, current - amount);
        return true;
    }

    /**
     * Check if player has enough currency
     */
    public boolean hasCurrency(UUID playerId, String currencyType, double amount) {
        return getCurrency(playerId, currencyType) >= amount;
    }

    /**
     * Load player currency from database
     */
    private void loadPlayerCurrency(UUID playerId, String currencyType) {
        double amount = plugin.getDatabaseManager().loadCurrency(playerId, currencyType);

        if (!playerCurrencies.containsKey(playerId)) {
            playerCurrencies.put(playerId, new HashMap<>());
        }

        playerCurrencies.get(playerId).put(currencyType, amount);
    }

    /**
     * Get all currencies for a player
     */
    public Map<String, Double> getAllCurrencies(UUID playerId) {
        if (!playerCurrencies.containsKey(playerId)) {
            playerCurrencies.put(playerId, new HashMap<>());
        }
        return playerCurrencies.get(playerId);
    }

    /**
     * Clear player cache
     */
    public void clearCache(UUID playerId) {
        playerCurrencies.remove(playerId);
    }
}
