package es.celestial.celestialdungeons.model;

import es.celestial.celestialdungeons.enums.MobRarity;
import org.bukkit.entity.EntityType;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a custom dungeon mob
 */
public class DungeonMob {

    private final String id;
    private String displayName;
    private EntityType entityType;
    private double maxHealth;
    private double damage;
    private double defense;
    private String modelId;
    private Map<String, Double> drops;
    private boolean isBoss;
    private MobRarity rarity;

    public DungeonMob(String id) {
        this.id = id;
        this.displayName = id;
        this.entityType = EntityType.ZOMBIE;
        this.maxHealth = 100.0;
        this.damage = 10.0;
        this.defense = 0.0;
        this.drops = new HashMap<>();
        this.isBoss = false;
        this.rarity = MobRarity.COMMON; // Default rarity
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

    public EntityType getEntityType() {
        return entityType;
    }

    public void setEntityType(EntityType entityType) {
        this.entityType = entityType;
    }

    public double getMaxHealth() {
        return maxHealth;
    }

    public void setMaxHealth(double maxHealth) {
        this.maxHealth = maxHealth;
    }

    public double getDamage() {
        return damage;
    }

    public void setDamage(double damage) {
        this.damage = damage;
    }

    public double getDefense() {
        return defense;
    }

    public void setDefense(double defense) {
        this.defense = defense;
    }

    public String getModelId() {
        return modelId;
    }

    public void setModelId(String modelId) {
        this.modelId = modelId;
    }

    public Map<String, Double> getDrops() {
        return drops;
    }

    public void setDrops(Map<String, Double> drops) {
        this.drops = drops;
    }

    public void addDrop(String currencyType, double amount) {
        this.drops.put(currencyType, amount);
    }

    public boolean isBoss() {
        return isBoss;
    }

    public void setBoss(boolean boss) {
        isBoss = boss;
    }

    public MobRarity getRarity() {
        return rarity;
    }

    public void setRarity(MobRarity rarity) {
        this.rarity = rarity;
    }
}
