package es.celestial.celestialdungeons.iapi;

import es.celestial.celestialdungeons.model.CustomEnchant;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Interface for Enchant API
 */
public interface ICelestialDungeonsEnchantAPI {

    /**
     * Get custom enchantment by ID
     */
    CustomEnchant getEnchant(String enchantId);

    /**
     * Get all custom enchantments
     */
    Collection<CustomEnchant> getAllEnchants();

    /**
     * Get player enchantment level
     */
    int getEnchantLevel(UUID playerId, String enchantId);

    /**
     * Set player enchantment level
     */
    void setEnchantLevel(UUID playerId, String enchantId, int level);

    /**
     * Add enchantment levels to player
     */
    void addEnchantLevel(UUID playerId, String enchantId, int levels);

    /**
     * Check if enchantment activates
     */
    boolean checkActivation(UUID playerId, String enchantId);

    /**
     * Get all player enchantments
     */
    Map<String, Integer> getPlayerEnchants(UUID playerId);

    /**
     * Register a custom enchantment
     */
    void registerEnchant(CustomEnchant enchant);
}
