package es.celestial.celestialdungeons.model;

import java.util.UUID;

/**
 * Represents a companion (pet-like creature that provides money multiplier)
 * Based on EnchantedMC Dungeons wiki
 */
public class Companion {

    private UUID companionId;
    private String companionType; // e.g., "chicken", "cow", "zombie"
    private String displayName;
    private CompanionRarity rarity;
    private int level;
    private String sourceZone; // Zone where it was obtained
    private int zoneLevel; // Higher zone = better multiplier
    private double baseMultiplier;
    private UUID ownerId;
    private boolean isActive;
    private long obtainedTime;

    /**
     * Companion rarity enum
     */
    public enum CompanionRarity {
        COMMON("&f&lCOMMON", 1.0, 1),
        UNCOMMON("&a&lUNCOMMON", 1.5, 2),
        RARE("&9&lRARE", 2.0, 3),
        EPIC("&5&lEPIC", 3.0, 4),
        LEGENDARY("&6&lLEGENDARY", 5.0, 5),
        MYTHIC("&d&lMYTHIC", 8.0, 6);

        private final String displayName;
        private final double multiplierBonus;
        private final int tier;

        CompanionRarity(String displayName, double multiplierBonus, int tier) {
            this.displayName = displayName;
            this.multiplierBonus = multiplierBonus;
            this.tier = tier;
        }

        public String getDisplayName() {
            return displayName;
        }

        public double getMultiplierBonus() {
            return multiplierBonus;
        }

        public int getTier() {
            return tier;
        }

        public CompanionRarity getNext() {
            int nextOrdinal = this.ordinal() + 1;
            if (nextOrdinal >= values().length) {
                return this; // Already max rarity
            }
            return values()[nextOrdinal];
        }

        public boolean canUpgrade() {
            return this.ordinal() < values().length - 1;
        }
    }

    public Companion(String companionType, CompanionRarity rarity, String sourceZone, int zoneLevel, UUID ownerId) {
        this.companionId = UUID.randomUUID();
        this.companionType = companionType;
        this.rarity = rarity;
        this.sourceZone = sourceZone;
        this.zoneLevel = zoneLevel;
        this.ownerId = ownerId;
        this.level = 1;
        this.isActive = false;
        this.obtainedTime = System.currentTimeMillis();
        this.displayName = generateDisplayName();
        this.baseMultiplier = calculateBaseMultiplier();
    }

    /**
     * Generate display name based on type and rarity
     */
    private String generateDisplayName() {
        String typeName = companionType.substring(0, 1).toUpperCase() + companionType.substring(1);
        return rarity.getDisplayName() + " &f" + typeName + " Companion";
    }

    /**
     * Calculate base multiplier (increases with zone level)
     */
    private double calculateBaseMultiplier() {
        // Base formula: zoneLevel * 0.1 * rarity bonus
        return zoneLevel * 0.1 * rarity.getMultiplierBonus();
    }

    /**
     * Get current money multiplier (scales with companion level)
     */
    public double getMoneyMultiplier() {
        // Multiplier increases slightly with companion level
        double levelBonus = 1.0 + (level * 0.05); // +5% per level
        return baseMultiplier * levelBonus;
    }

    /**
     * Level up companion
     */
    public void levelUp() {
        this.level++;
        updateDisplayName();
    }

    /**
     * Set level
     */
    public void setLevel(int level) {
        this.level = Math.max(1, level);
        updateDisplayName();
    }

    /**
     * Upgrade rarity (fusion)
     */
    public boolean upgradeRarity() {
        if (!rarity.canUpgrade()) {
            return false;
        }
        this.rarity = rarity.getNext();
        this.baseMultiplier = calculateBaseMultiplier();
        updateDisplayName();
        return true;
    }

    /**
     * Update display name when stats change
     */
    private void updateDisplayName() {
        this.displayName = generateDisplayName();
    }

    /**
     * Activate/deactivate companion
     */
    public void setActive(boolean active) {
        this.isActive = active;
    }

    /**
     * Check if companion can be fused with another
     */
    public boolean canFuseWith(Companion other) {
        // Can only fuse companions of same type and rarity
        return this.companionType.equals(other.companionType) &&
               this.rarity == other.rarity &&
               !this.companionId.equals(other.companionId);
    }

    // Getters
    public UUID getCompanionId() {
        return companionId;
    }

    public String getCompanionType() {
        return companionType;
    }

    public String getDisplayName() {
        return displayName;
    }

    public CompanionRarity getRarity() {
        return rarity;
    }

    public int getLevel() {
        return level;
    }

    public String getSourceZone() {
        return sourceZone;
    }

    public int getZoneLevel() {
        return zoneLevel;
    }

    public double getBaseMultiplier() {
        return baseMultiplier;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public boolean isActive() {
        return isActive;
    }

    public long getObtainedTime() {
        return obtainedTime;
    }

    // Setters
    public void setCompanionId(UUID companionId) {
        this.companionId = companionId;
    }

    public void setRarity(CompanionRarity rarity) {
        this.rarity = rarity;
        this.baseMultiplier = calculateBaseMultiplier();
        updateDisplayName();
    }

    public void setSourceZone(String sourceZone) {
        this.sourceZone = sourceZone;
    }

    public void setZoneLevel(int zoneLevel) {
        this.zoneLevel = zoneLevel;
        this.baseMultiplier = calculateBaseMultiplier();
    }

    public void setOwnerId(UUID ownerId) {
        this.ownerId = ownerId;
    }

    public void setObtainedTime(long obtainedTime) {
        this.obtainedTime = obtainedTime;
    }

    @Override
    public String toString() {
        return "Companion{" +
                "type='" + companionType + '\'' +
                ", rarity=" + rarity +
                ", level=" + level +
                ", zone='" + sourceZone + '\'' +
                ", multiplier=" + String.format("%.2f", getMoneyMultiplier()) +
                ", active=" + isActive +
                '}';
    }
}
