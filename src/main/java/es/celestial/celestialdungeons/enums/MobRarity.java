package es.celestial.celestialdungeons.enums;

/**
 * Mob rarities with different drop multipliers
 * Based on EnchantedMC Dungeons wiki
 */
public enum MobRarity {
    COMMON("common", "&fCommon", 1.0),
    RARE("rare", "&9Rare", 2.0),
    EPIC("epic", "&5Epic", 3.5),
    LEGENDARY("legendary", "&6Legendary", 5.0);

    private final String id;
    private final String displayName;
    private final double dropMultiplier;

    MobRarity(String id, String displayName, double dropMultiplier) {
        this.id = id;
        this.displayName = displayName;
        this.dropMultiplier = dropMultiplier;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getDropMultiplier() {
        return dropMultiplier;
    }

    /**
     * Get mob rarity by ID
     */
    public static MobRarity fromId(String id) {
        for (MobRarity rarity : values()) {
            if (rarity.getId().equalsIgnoreCase(id)) {
                return rarity;
            }
        }
        return COMMON; // Default to common if not found
    }
}
