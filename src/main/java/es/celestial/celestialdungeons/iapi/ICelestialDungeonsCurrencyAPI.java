package es.celestial.celestialdungeons.iapi;

import java.util.Map;
import java.util.UUID;

/**
 * Interface for Currency API
 */
public interface ICelestialDungeonsCurrencyAPI {

    /**
     * Get player currency
     */
    double getCurrency(UUID playerId, String currencyType);

    /**
     * Set player currency
     */
    void setCurrency(UUID playerId, String currencyType, double amount);

    /**
     * Add currency to player
     */
    void addCurrency(UUID playerId, String currencyType, double amount);

    /**
     * Remove currency from player
     */
    boolean removeCurrency(UUID playerId, String currencyType, double amount);

    /**
     * Check if player has currency
     */
    boolean hasCurrency(UUID playerId, String currencyType, double amount);

    /**
     * Get all currencies for a player
     */
    Map<String, Double> getAllCurrencies(UUID playerId);
}
