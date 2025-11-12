package es.celestial.celestialdungeons.listener;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.model.CustomSword;
import es.celestial.celestialdungeons.model.MobInstance;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Listener for combat events
 */
public class CombatListener implements Listener {

    private final CelestialDungeons plugin;
    private final Random random;

    public CombatListener(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.random = new Random();
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        // Player attacking entity
        if (event.getDamager() instanceof Player) {
            Player player = (Player) event.getDamager();
            Entity target = event.getEntity();

            // Check if target is a dungeon mob
            MobInstance mobInstance = plugin.getMobManager().getMobInstance(target.getUniqueId());
            if (mobInstance == null) {
                return;
            }

            // Cancel vanilla damage
            event.setCancelled(true);

            // Get custom sword
            ItemStack weapon = player.getInventory().getItemInMainHand();
            CustomSword sword = plugin.getSwordManager().getSwordFromItem(weapon);

            double damage;
            if (sword != null) {
                // Custom sword damage
                damage = plugin.getSwordManager().getSwordDamage(player, sword);
            } else {
                // Default damage
                damage = 5.0;
            }

            // Check for critical hit
            boolean isCritical = false;
            double critChance = plugin.getConfigManager().getMainConfig()
                .getDouble("combat.critical-chance", 0.15);

            if (random.nextDouble() < critChance) {
                isCritical = true;
                double critMultiplier = plugin.getConfigManager().getMainConfig()
                    .getDouble("combat.critical-multiplier", 1.5);
                damage *= critMultiplier;
            }

            // Apply damage
            mobInstance.damage(damage);

            // Award sword exp for swing
            plugin.getToolExpManager().onSwing(player);

            // Mark player as in combat
            plugin.getActionbarManager().markCombat(player);

            // Update boss bar
            plugin.getBossBarManager().updateMobHealth(player, mobInstance);

            // Send damage message
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("mob", mobInstance.getMobType().getDisplayName());
            placeholders.put("damage", String.valueOf((int) damage));

            if (isCritical) {
                MessageUtil.send(player, "combat.mob-critical", placeholders);
                // Show critical hit title (disabled by default in config)
                plugin.getTitleManager().showCriticalHit(player, damage);
            } else {
                MessageUtil.send(player, "combat.mob-hit", placeholders);
            }

            // Check if mob is dead
            if (mobInstance.isDead()) {
                handleMobDeath(mobInstance, player);
            }

            Logger.debug(player.getName() + " hit " + mobInstance.getMobType().getId() +
                " for " + (int) damage + " damage" + (isCritical ? " (CRITICAL)" : ""));
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();

        // Check if it's a dungeon mob
        MobInstance mobInstance = plugin.getMobManager().getMobInstance(entity.getUniqueId());
        if (mobInstance == null) {
            return;
        }

        // Clear drops (we handle rewards ourselves)
        event.getDrops().clear();
        event.setDroppedExp(0);

        // Find killer
        Player killer = entity.getKiller();
        if (killer != null) {
            handleMobDeath(mobInstance, killer);
        }
    }

    /**
     * Handle mob death
     */
    private void handleMobDeath(MobInstance mobInstance, Player killer) {
        if (!mobInstance.isAlive()) {
            return;
        }

        mobInstance.setDead(true);

        // Send kill message
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("mob", mobInstance.getMobType().getDisplayName());
        MessageUtil.send(killer, "combat.mob-killed", placeholders);

        // Give XP
        double xp = mobInstance.getMobType().getMaxHealth() * 0.5; // 50% of health as XP
        plugin.getLevelingManager().addXP(killer, xp);

        // Give sword exp for kill
        plugin.getToolExpManager().onKill(killer);

        // Chance to drop companion egg (Phase 3)
        es.celestial.celestialdungeons.storage.data.EdPlayer edPlayer =
            plugin.getStorageManager().getPlayer(killer.getUniqueId());
        if (edPlayer != null && edPlayer.isInZone()) {
            String zoneId = edPlayer.getCurrentZoneId();
            int zoneLevel = edPlayer.getCurrentStage() + 1; // Stage as zone level
            plugin.getCompanionManager().onMobKill(killer, mobInstance.getMobType().getId(), zoneId, zoneLevel);
        }

        // Update summary
        plugin.getSummaryManager().addMobKill(killer.getUniqueId(), mobInstance.getMobType().getDisplayName());
        plugin.getSummaryManager().addXPGained(killer.getUniqueId(), xp);

        // Handle via MobManager (gives drops, checks stage completion)
        plugin.getMobManager().handleMobDeath(mobInstance, killer.getUniqueId());

        // Hide boss bar
        plugin.getBossBarManager().hideMobHealth(killer);

        Logger.debug(killer.getName() + " killed " + mobInstance.getMobType().getId());
    }
}
