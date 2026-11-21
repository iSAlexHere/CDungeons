package net.celestialmc.dungeons.mob;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonBossKillEvent;
import net.celestialmc.dungeons.api.event.DungeonMobDamageEvent;
import net.celestialmc.dungeons.api.event.DungeonMobKillEvent;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.dungeon.DungeonSession;
import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.enchant.EnchantContext;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The damage pipeline. Vanilla damage is always cancelled; hits are routed here and applied to the
 * mob's custom double health.
 *
 * <pre>
 * attack()  base damage x "damage" multiplier
 *   -> HIT enchants (Critical)            may change the damage
 *   -> damage()  DungeonMobDamageEvent    -> health -= damage -> kill() when it reaches 0
 *   -> AFTER_HIT enchants (Lightning, Explosion, Execute)
 * kill()    rewards x multipliers -> DungeonMobKillEvent -> give -> KILL enchants -> xp/levels
 * </pre>
 */
public final class CombatManager {

    private final CelestialDungeons plugin;
    private final Map<UUID, Long> lastHit = new HashMap<>();

    public CombatManager(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    public void forget(UUID uuid) {
        lastHit.remove(uuid);
    }

    /** A direct hit from the player (click or autofight). */
    public void attack(Player player, ActiveMob mob, DungeonMobDamageEvent.Cause cause) {
        if (mob.isDead() || !mob.owner().equals(player.getUniqueId())) return;
        PlayerData data = plugin.data().get(player);
        DungeonSession session = plugin.dungeons().session(player);
        if (data == null || session == null) return;

        if (plugin.getConfig().getBoolean("combat.require-sword", true)
                && !plugin.swords().isSword(player.getInventory().getItemInMainHand())) {
            if (cause == DungeonMobDamageEvent.Cause.MELEE) plugin.rewards().hint(player, "combat.need-sword");
            return;
        }
        if (cause == DungeonMobDamageEvent.Cause.MELEE) {
            // Soft click-rate limit so auto-clickers cannot out-damage the intended ceiling.
            long now = System.currentTimeMillis();
            long minInterval = plugin.getConfig().getLong("combat.min-hit-interval-ms", 50);
            Long last = lastHit.get(player.getUniqueId());
            if (last != null && now - last < minInterval) return;
            lastHit.put(player.getUniqueId(), now);
        }

        double damage = plugin.getConfig().getDouble("combat.base-damage", 5.0) * plugin.multipliers().get(player, data, "damage");
        EnchantContext context = new EnchantContext(plugin, player, data, session, mob, damage, cause);
        plugin.enchants().trigger(Enchant.Trigger.HIT, context);
        damage(player, data, session, mob, context.damage(), context.critical(), cause);
        plugin.enchants().trigger(Enchant.Trigger.AFTER_HIT, context);
    }

    /**
     * Applies damage to a mob. Used by direct hits, by area enchants and by the API.
     *
     * @return true if the mob died
     */
    public boolean damage(Player player, PlayerData data, DungeonSession session, ActiveMob mob, double amount,
                          boolean critical, DungeonMobDamageEvent.Cause cause) {
        if (mob.isDead() || amount <= 0 || Double.isNaN(amount)) return false;
        DungeonMobDamageEvent event = new DungeonMobDamageEvent(player, mob, amount, critical, cause);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || event.getDamage() <= 0 || mob.isDead()) return false;

        mob.setHealth(mob.health() - event.getDamage());
        if (mob.health() <= 0) {
            kill(player, data, session, mob);
            return true;
        }
        plugin.mobs().hurt(mob);
        plugin.mobs().updateName(mob);
        if (mob.isBoss()) plugin.dungeons().updateBossBar(session);
        if (cause != DungeonMobDamageEvent.Cause.ENCHANT) {
            Text.sound(player, plugin.getConfig().getString(critical ? "sounds.critical" : "sounds.hit"));
        }
        return false;
    }

    /** Kills the mob and pays out. Safe to call on an already dead mob (no-op), so rewards can never be paid twice. */
    public void kill(Player player, PlayerData data, DungeonSession session, ActiveMob mob) {
        if (mob.isDead()) return;
        Dungeon dungeon = session.dungeon();
        MobType type = mob.type();
        boolean boss = mob.isBoss();
        // Marks the mob dead and removes it from every index BEFORE anything is paid.
        plugin.dungeons().removeMob(session, mob, true);

        Map<String, Double> rewards = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : type.rewards().entrySet()) {
            if (!plugin.currencies().exists(entry.getKey())) continue;
            rewards.put(entry.getKey(), entry.getValue() * plugin.multipliers().get(player, data, entry.getKey()));
        }
        double xp = type.xp() * plugin.multipliers().get(player, data, "xp");

        DungeonMobKillEvent event = boss
                ? new DungeonBossKillEvent(player, dungeon, mob, rewards, xp)
                : new DungeonMobKillEvent(player, dungeon, mob, rewards, xp);
        Bukkit.getPluginManager().callEvent(event);

        for (Map.Entry<String, Double> entry : event.getRewards().entrySet()) {
            Double amount = entry.getValue();
            if (amount == null || amount <= 0 || amount.isNaN() || !plugin.currencies().exists(entry.getKey())) continue;
            data.add(entry.getKey(), amount);
            plugin.rewards().add(player, entry.getKey(), amount);
        }
        data.addKill(dungeon.id(), boss);
        double heal = plugin.getConfig().getDouble("combat.heal-on-kill", 1.0);
        if (heal > 0 && !player.isDead()) {
            AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
            double cap = maxHealth == null ? 20.0 : maxHealth.getValue();
            player.setHealth(Math.min(cap, player.getHealth() + heal));
        }
        Text.sound(player, plugin.getConfig().getString(boss ? "sounds.boss-kill" : "sounds.kill"));

        plugin.enchants().trigger(Enchant.Trigger.KILL,
                new EnchantContext(plugin, player, data, session, mob, 0, DungeonMobDamageEvent.Cause.ENCHANT));

        if (boss) {
            plugin.messages().send(player, "boss.killed", "boss", type.name(), "zone", dungeon.displayName());
        } else {
            plugin.dungeons().countKill(session, data);
        }
        // Last: a level-up can auto-rebirth, which may move the player to another zone.
        if (event.getXp() > 0) {
            plugin.rewards().add(player, "xp", event.getXp());
            plugin.levels().addXp(player, data, event.getXp());
        }
    }
}
