package net.celestialmc.dungeons.mob;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonMobDamageEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.SlimeSplitEvent;

/** Keeps dungeon mobs inert (no vanilla damage, drops, burning, splitting) and routes player hits to combat. */
public final class MobListener implements Listener {

    private final CelestialDungeons plugin;

    public MobListener(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDamage(EntityDamageEvent event) {
        ActiveMob mob = plugin.mobs().get(event.getEntity());
        if (mob == null) return;
        // Vanilla health is never used: the custom double health is the only source of truth.
        event.setCancelled(true);
        if (event instanceof EntityDamageByEntityEvent byEntity
                && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                && byEntity.getDamager() instanceof Player player) {
            plugin.combat().attack(player, mob, DungeonMobDamageEvent.Cause.MELEE);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(EntityDeathEvent event) {
        // Killed mobs already left the index, hence the tag check.
        if (event.getEntity().getScoreboardTags().contains(MobManager.TAG)) {
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombust(EntityCombustEvent event) {
        if (plugin.mobs().get(event.getEntity()) != null) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTransform(EntityTransformEvent event) {
        if (plugin.mobs().get(event.getEntity()) != null) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSplit(SlimeSplitEvent event) {
        if (event.getEntity().getScoreboardTags().contains(MobManager.TAG)) event.setCancelled(true);
    }
}
