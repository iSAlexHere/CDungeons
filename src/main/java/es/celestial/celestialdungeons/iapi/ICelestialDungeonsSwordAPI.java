package es.celestial.celestialdungeons.iapi;

import es.celestial.celestialdungeons.model.CustomSword;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;

/**
 * Interface for Sword API
 */
public interface ICelestialDungeonsSwordAPI {

    /**
     * Get custom sword by ID
     */
    CustomSword getSword(String swordId);

    /**
     * Get all custom swords
     */
    Collection<CustomSword> getAllSwords();

    /**
     * Give sword to player
     */
    void giveSword(Player player, String swordId);

    /**
     * Get sword from ItemStack
     */
    CustomSword getSwordFromItem(ItemStack item);

    /**
     * Check if item is a custom sword
     */
    boolean isCustomSword(ItemStack item);

    /**
     * Get sword damage for player
     */
    double getSwordDamage(Player player, CustomSword sword);

    /**
     * Get player's current sword damage
     */
    double getPlayerSwordDamage(Player player);

    /**
     * Register a custom sword
     */
    void registerSword(CustomSword sword);
}
