package net.celestialmc.dungeons.enchant;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonMobDamageEvent;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.dungeon.DungeonSession;
import net.celestialmc.dungeons.mob.ActiveMob;
import org.bukkit.entity.Player;

/**
 * Everything an enchant needs when it procs. One context is shared by all enchants of the same
 * hit, so a HIT enchant that changes {@link #damage()} affects the ones after it.
 */
public final class EnchantContext {

    private final CelestialDungeons plugin;
    private final Player player;
    private final PlayerData data;
    private final DungeonSession session;
    private final ActiveMob mob;
    private final DungeonMobDamageEvent.Cause cause;
    private double damage;
    private boolean critical;
    private int level;
    private double value;

    public EnchantContext(CelestialDungeons plugin, Player player, PlayerData data, DungeonSession session, ActiveMob mob,
                          double damage, DungeonMobDamageEvent.Cause cause) {
        this.plugin = plugin;
        this.player = player;
        this.data = data;
        this.session = session;
        this.mob = mob;
        this.damage = damage;
        this.cause = cause;
    }

    public CelestialDungeons plugin() {
        return plugin;
    }

    public Player player() {
        return player;
    }

    public PlayerData data() {
        return data;
    }

    public DungeonSession session() {
        return session;
    }

    /** The mob that was hit or killed. */
    public ActiveMob mob() {
        return mob;
    }

    public DungeonMobDamageEvent.Cause cause() {
        return cause;
    }

    /** Damage of the hit that triggered the enchant. */
    public double damage() {
        return damage;
    }

    public void setDamage(double damage) {
        this.damage = Math.max(0, damage);
    }

    public boolean critical() {
        return critical;
    }

    public void setCritical(boolean critical) {
        this.critical = critical;
    }

    /** Level of the enchant currently being processed. */
    public int level() {
        return level;
    }

    /** Result of the current enchant's value formula (possibly modified by an EnchantProcEvent listener). */
    public double value() {
        return value;
    }

    void current(int level, double value) {
        this.level = level;
        this.value = value;
    }
}
