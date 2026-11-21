package net.celestialmc.dungeons.enchant.impl;

import net.celestialmc.dungeons.api.event.DungeonMobDamageEvent;
import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.enchant.EnchantContext;
import net.celestialmc.dungeons.mob.ActiveMob;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/**
 * Lightning / Explosion: chance on hit to damage the player's other mobs around the target.
 * value = fraction of the hit's damage dealt to each nearby mob (0.5 = 50%).
 *
 * <p>Targets come from the player's own session list (at most "max mobs" entries), never from a
 * world entity scan.</p>
 */
public final class AreaEnchant extends Enchant {

    public enum Style {LIGHTNING, EXPLOSION}

    private final Style style;
    private double radius = 5;
    private int maxTargets = 5;
    private String sound;

    public AreaEnchant(String id, Style style) {
        super(id);
        this.style = style;
        this.sound = style == Style.LIGHTNING ? "entity.lightning_bolt.impact,0.6,1.4" : "entity.generic.explode,0.6,1.2";
    }

    @Override
    protected void loadExtra(ConfigurationSection section) {
        radius = section.getDouble("radius", radius);
        maxTargets = Math.max(1, section.getInt("max-targets", maxTargets));
        sound = section.getString("sound", sound);
    }

    @Override
    public Trigger trigger() {
        return Trigger.AFTER_HIT;
    }

    @Override
    public boolean canProc(EnchantContext context, int level) {
        // Only direct hits chain; area damage must not trigger more area damage.
        return context.cause() != DungeonMobDamageEvent.Cause.ENCHANT;
    }

    @Override
    public void proc(EnchantContext context) {
        Player player = context.player();
        Location center = context.mob().entity().getLocation();
        double damage = context.damage() * Math.max(0, context.value());
        double radiusSquared = radius * radius;
        effect(player, center.clone().add(0, 1, 0));
        int hit = 0;
        // targets() returns a copy, so mobs dying mid-loop cannot break the iteration.
        for (ActiveMob target : context.session().targets()) {
            if (hit >= maxTargets) break;
            if (target == context.mob() || target.isDead()) continue;
            Location location = target.entity().getLocation();
            if (location.getWorld() != center.getWorld() || location.distanceSquared(center) > radiusSquared) continue;
            effect(player, location.add(0, 1, 0));
            context.plugin().combat().damage(player, context.data(), context.session(), target, damage, false,
                    DungeonMobDamageEvent.Cause.ENCHANT);
            hit++;
        }
        Text.sound(player, sound);
    }

    private void effect(Player player, Location location) {
        if (style == Style.LIGHTNING) {
            player.spawnParticle(Particle.ELECTRIC_SPARK, location, 25, 0.2, 0.9, 0.2, 0.05);
            player.spawnParticle(Particle.END_ROD, location, 6, 0.1, 0.9, 0.1, 0.01);
        } else {
            player.spawnParticle(Particle.EXPLOSION, location, 1);
            player.spawnParticle(Particle.FLAME, location, 12, 0.4, 0.4, 0.4, 0.05);
        }
    }
}
