package net.celestialmc.dungeons.dungeon;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonMobDamageEvent;
import net.celestialmc.dungeons.mob.ActiveMob;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * /autofight: periodically hits the player's own nearest mob.
 *
 * <p>Speed and range come from permissions: {@code dungeons.autofight.speed.<ticks>} (lowest wins)
 * and {@code dungeons.autofight.range.<blocks>} (highest wins), with defaults from config.yml.
 * Only players who toggled it on are iterated, and each one only looks at their own mob list.</p>
 */
public final class AutoFightManager {

    private final CelestialDungeons plugin;
    /** Player -> server tick of their next automatic hit. */
    private final Map<UUID, Long> enabled = new HashMap<>();
    private long tick;

    public AutoFightManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    public boolean isEnabled(UUID uuid) {
        return enabled.containsKey(uuid);
    }

    /** @return the new state */
    public boolean toggle(Player player) {
        if (enabled.remove(player.getUniqueId()) != null) return false;
        enabled.put(player.getUniqueId(), tick);
        return true;
    }

    public void disable(UUID uuid) {
        enabled.remove(uuid);
    }

    public int interval(Player player) {
        int def = Math.max(1, plugin.getConfig().getInt("autofight.default-interval-ticks", 20));
        int min = Math.max(1, plugin.getConfig().getInt("autofight.min-interval-ticks", 2));
        return (int) Math.max(min, plugin.permissions().lowest(player, "dungeons.autofight.speed.", def));
    }

    public double range(Player player) {
        double def = plugin.getConfig().getDouble("autofight.default-range", 5.0);
        double max = plugin.getConfig().getDouble("autofight.max-range", 32.0);
        return Math.min(max, plugin.permissions().highest(player, "dungeons.autofight.range.", def));
    }

    private void tick() {
        tick++;
        if (enabled.isEmpty()) return;
        for (Iterator<Map.Entry<UUID, Long>> iterator = enabled.entrySet().iterator(); iterator.hasNext(); ) {
            Map.Entry<UUID, Long> entry = iterator.next();
            if (entry.getValue() > tick) continue;
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null) {
                iterator.remove();
                continue;
            }
            if (!player.hasPermission("dungeons.autofight")) {
                iterator.remove();
                plugin.messages().send(player, "autofight.disabled");
                continue;
            }
            entry.setValue(tick + interval(player));
            DungeonSession session = plugin.dungeons().session(player);
            if (session == null || player.isDead()) continue;

            ActiveMob target = nearest(session, player.getLocation(), range(player));
            if (target == null) continue;
            player.swingMainHand();
            plugin.combat().attack(player, target, DungeonMobDamageEvent.Cause.AUTOFIGHT);
        }
    }

    private ActiveMob nearest(DungeonSession session, Location from, double range) {
        ActiveMob best = null;
        double bestDistance = range * range;
        ActiveMob boss = session.boss();
        if (boss != null && !boss.isDead() && boss.entity().getWorld() == from.getWorld()) {
            double distance = boss.entity().getLocation().distanceSquared(from);
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = boss;
            }
        }
        for (ActiveMob mob : session.mobs()) {
            if (mob.isDead() || mob.entity().getWorld() != from.getWorld()) continue;
            double distance = mob.entity().getLocation().distanceSquared(from);
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = mob;
            }
        }
        return best;
    }
}
