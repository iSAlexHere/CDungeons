package net.celestialmc.dungeons.mob;

import org.bukkit.entity.LivingEntity;

import java.util.UUID;

/** A spawned mob owned by exactly one player. Health is tracked here, not on the vanilla entity. */
public final class ActiveMob {

    private final LivingEntity entity;
    private final MobType type;
    private final UUID owner;
    private final double maxHealth;
    private final long expiresAt;
    private double health;
    private boolean dead;

    ActiveMob(LivingEntity entity, MobType type, UUID owner) {
        this.entity = entity;
        this.type = type;
        this.owner = owner;
        this.maxHealth = type.health();
        this.health = type.health();
        this.expiresAt = type.boss() && type.timeLimit() > 0 ? System.currentTimeMillis() + type.timeLimit() * 1000L : 0;
    }

    public LivingEntity entity() {
        return entity;
    }

    public MobType type() {
        return type;
    }

    public UUID owner() {
        return owner;
    }

    public double health() {
        return health;
    }

    public double maxHealth() {
        return maxHealth;
    }

    public void setHealth(double health) {
        this.health = Math.max(0, Math.min(maxHealth, health));
    }

    public boolean isBoss() {
        return type.boss();
    }

    public boolean isDead() {
        return dead;
    }

    void markDead() {
        this.dead = true;
    }

    /** Epoch millis at which a boss despawns, 0 = never. */
    public long expiresAt() {
        return expiresAt;
    }
}
