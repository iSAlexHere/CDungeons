package es.celestial.celestialdungeons.iapi.enchant;

/**
 * API interface for custom enchantments
 */
public interface APIEnchant {

    /**
     * Get enchantment ID
     */
    String getId();

    /**
     * Get enchantment display name
     */
    String getDisplayName();

    /**
     * Get enchantment description
     */
    String getDescription();

    /**
     * Get max level
     */
    int getMaxLevel();

    /**
     * Get base activation chance
     */
    double getBaseChance();

    /**
     * Get chance per level
     */
    double getChancePerLevel();

    /**
     * Calculate activation chance for a given level
     */
    double calculateChance(int level);

    /**
     * Get enchantment type
     */
    String getType();
}
