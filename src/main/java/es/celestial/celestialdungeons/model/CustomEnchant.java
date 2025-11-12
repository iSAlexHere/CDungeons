package es.celestial.celestialdungeons.model;

/**
 * Represents a custom enchantment
 */
public class CustomEnchant {

    private final String id;
    private String displayName;
    private String description;
    private int maxLevel;
    private EnchantType type;
    private double baseChance;
    private double chancePerLevel;

    public CustomEnchant(String id) {
        this.id = id;
        this.displayName = id;
        this.description = "";
        this.maxLevel = 10;
        this.type = EnchantType.COMBAT;
        this.baseChance = 0.1;
        this.chancePerLevel = 0.05;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getMaxLevel() {
        return maxLevel;
    }

    public void setMaxLevel(int maxLevel) {
        this.maxLevel = maxLevel;
    }

    public EnchantType getType() {
        return type;
    }

    public void setType(EnchantType type) {
        this.type = type;
    }

    public double getBaseChance() {
        return baseChance;
    }

    public void setBaseChance(double baseChance) {
        this.baseChance = baseChance;
    }

    public double getChancePerLevel() {
        return chancePerLevel;
    }

    public void setChancePerLevel(double chancePerLevel) {
        this.chancePerLevel = chancePerLevel;
    }

    /**
     * Calculate enchantment chance for a given level
     */
    public double calculateChance(int level) {
        return baseChance + (chancePerLevel * level);
    }

    /**
     * Enchantment types
     */
    public enum EnchantType {
        COMBAT,
        UTILITY,
        SPECIAL
    }
}
