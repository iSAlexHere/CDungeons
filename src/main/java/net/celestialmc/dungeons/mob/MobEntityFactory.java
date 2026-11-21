package net.celestialmc.dungeons.mob;

import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * Creates the Bukkit entity behind an {@link ActiveMob}. Kept behind an interface so the session
 * and combat logic can be exercised without a full server implementation; the plugin always uses
 * {@link PaperMobEntityFactory}.
 */
public interface MobEntityFactory {

    /**
     * Spawns the entity for one player only.
     *
     * @return the entity, or null if it could not be spawned (cancelled, peaceful world...)
     */
    LivingEntity spawn(Player owner, MobType type, Location location);

    /** Visual feedback for a non-lethal hit. */
    void hurt(LivingEntity entity);
}
