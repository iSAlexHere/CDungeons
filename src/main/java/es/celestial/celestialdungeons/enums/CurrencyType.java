package es.celestial.celestialdungeons.enums;

/**
 * Types of currencies in CelestialDungeons
 * Based on EnchantedMC Dungeons wiki
 */
public enum CurrencyType {
    /**
     * Money - Main currency for progression
     * Used for: Sword skins, companions, upgrades
     * Gained from: Killing mobs, zone completion
     */
    MONEY("money", "&6Money", "&6"),

    /**
     * Souls - Used for soul-tier enchant upgrades
     * Gained from: Killing mobs
     * Used for: Enchant upgrades (soul tier)
     */
    SOULS("souls", "&bSouls", "&b"),

    /**
     * Essence - Used for essence-tier enchant upgrades
     * Gained from: Killing mobs (lower drop rate than souls)
     * Used for: Enchant upgrades (essence tier), pet upgrades
     */
    ESSENCE("essence", "&dEssence", "&d");

    private final String id;
    private final String displayName;
    private final String color;

    CurrencyType(String id, String displayName, String color) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getColor() {
        return color;
    }

    /**
     * Get currency type by ID
     */
    public static CurrencyType fromId(String id) {
        for (CurrencyType type : values()) {
            if (type.getId().equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }
}
