package es.celestial.celestialdungeons.iapi.enchant;

/**
 * Data class for custom enchantments
 */
public class CustomEnchantData implements APIEnchant {

    private final String id;
    private final String displayName;
    private final String description;
    private final int maxLevel;
    private final double baseChance;
    private final double chancePerLevel;
    private final String type;

    public CustomEnchantData(String id, String displayName, String description, int maxLevel,
                            double baseChance, double chancePerLevel, String type) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.maxLevel = maxLevel;
        this.baseChance = baseChance;
        this.chancePerLevel = chancePerLevel;
        this.type = type;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public int getMaxLevel() {
        return maxLevel;
    }

    @Override
    public double getBaseChance() {
        return baseChance;
    }

    @Override
    public double getChancePerLevel() {
        return chancePerLevel;
    }

    @Override
    public double calculateChance(int level) {
        return baseChance + (chancePerLevel * level);
    }

    @Override
    public String getType() {
        return type;
    }
}
