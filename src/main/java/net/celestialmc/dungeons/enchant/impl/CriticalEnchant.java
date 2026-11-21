package net.celestialmc.dungeons.enchant.impl;

import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.enchant.EnchantContext;
import org.bukkit.Particle;

/** Chance to multiply the damage of a hit. value = damage multiplier (2 = double damage). */
public final class CriticalEnchant extends Enchant {

    public CriticalEnchant(String id) {
        super(id);
    }

    @Override
    public Trigger trigger() {
        return Trigger.HIT;
    }

    @Override
    public void proc(EnchantContext context) {
        context.setDamage(context.damage() * Math.max(1, context.value()));
        context.setCritical(true);
        // Particles are sent to the owner only: nobody else can see the mob anyway.
        context.player().spawnParticle(Particle.CRIT, context.mob().entity().getLocation().add(0, 1, 0), 12, 0.3, 0.4, 0.3, 0.2);
    }
}
