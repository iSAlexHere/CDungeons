package es.celestial.celestialdungeons.iapi.enchant;

import java.util.UUID;

/**
 * Data class for player enchantment progress
 */
public class EnchantData {

    private final UUID playerId;
    private final String enchantId;
    private int level;
    private double progress;

    public EnchantData(UUID playerId, String enchantId, int level, double progress) {
        this.playerId = playerId;
        this.enchantId = enchantId;
        this.level = level;
        this.progress = progress;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getEnchantId() {
        return enchantId;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public double getProgress() {
        return progress;
    }

    public void setProgress(double progress) {
        this.progress = progress;
    }

    public void addProgress(double amount) {
        this.progress += amount;
    }
}
