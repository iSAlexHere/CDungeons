package es.celestial.celestialdungeons.model;

import org.bukkit.entity.LivingEntity;

import java.util.UUID;

/**
 * Represents an active mob instance in a zone
 */
public class MobInstance {

    private final UUID entityId;
    private final DungeonMob mobType;
    private final LivingEntity entity;
    private double currentHealth;
    private final double maxHealth;
    private final ZoneSession session;
    private boolean isDead;

    public MobInstance(UUID entityId, DungeonMob mobType, LivingEntity entity, ZoneSession session) {
        this.entityId = entityId;
        this.mobType = mobType;
        this.entity = entity;
        this.maxHealth = mobType.getMaxHealth();
        this.currentHealth = maxHealth;
        this.session = session;
        this.isDead = false;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public DungeonMob getMobType() {
        return mobType;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public double getCurrentHealth() {
        return currentHealth;
    }

    public void setCurrentHealth(double currentHealth) {
        this.currentHealth = Math.max(0, currentHealth);
        if (this.currentHealth <= 0) {
            this.isDead = true;
        }
    }

    public void damage(double amount) {
        setCurrentHealth(currentHealth - amount);
    }

    public void heal(double amount) {
        setCurrentHealth(Math.min(currentHealth + amount, maxHealth));
    }

    public double getMaxHealth() {
        return maxHealth;
    }

    public double getHealthPercentage() {
        return (currentHealth / maxHealth) * 100;
    }

    public ZoneSession getSession() {
        return session;
    }

    public boolean isDead() {
        return isDead;
    }

    public void setDead(boolean dead) {
        isDead = dead;
    }

    public boolean isAlive() {
        return !isDead && entity != null && entity.isValid();
    }
}
