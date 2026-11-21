package net.celestialmc.dungeons.enchant.impl;

import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.enchant.EnchantContext;
import net.celestialmc.dungeons.mob.ActiveMob;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;

/** Chance to instantly finish a mob that survived a hit with little health. value = health threshold in percent. */
public final class ExecuteEnchant extends Enchant {

    private boolean affectsBosses;

    public ExecuteEnchant(String id) {
        super(id);
    }

    @Override
    protected void loadExtra(ConfigurationSection section) {
        affectsBosses = section.getBoolean("affects-bosses", false);
    }

    @Override
    public Trigger trigger() {
        return Trigger.AFTER_HIT;
    }

    @Override
    public boolean canProc(EnchantContext context, int level) {
        ActiveMob mob = context.mob();
        if (mob.isDead() || (mob.isBoss() && !affectsBosses)) return false;
        return mob.health() / mob.maxHealth() * 100.0 <= value(level);
    }

    @Override
    public void proc(EnchantContext context) {
        ActiveMob mob = context.mob();
        // An EnchantProcEvent listener may have lowered the threshold: re-check against the final value.
        if (mob.isDead() || mob.health() / mob.maxHealth() * 100.0 > context.value()) return;
        context.player().spawnParticle(Particle.SWEEP_ATTACK, mob.entity().getLocation().add(0, 1, 0), 3, 0.3, 0.3, 0.3, 0);
        context.plugin().combat().kill(context.player(), context.data(), context.session(), mob);
    }
}
