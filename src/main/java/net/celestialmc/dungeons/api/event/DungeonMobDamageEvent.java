package net.celestialmc.dungeons.api.event;

import net.celestialmc.dungeons.mob.ActiveMob;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Fired on the main thread before a player's damage is applied to one of their dungeon mobs.
 * Cancel it to ignore the hit, or change the damage (pets, armor sets, perks...).
 */
public class DungeonMobDamageEvent extends PlayerEvent implements Cancellable {

    /** Where the damage came from. */
    public enum Cause {
        /** A normal left-click hit. */
        MELEE,
        /** A hit performed by /autofight. */
        AUTOFIGHT,
        /** Secondary damage dealt by an enchant (Lightning, Explosion, Execute...). */
        ENCHANT,
        /** Damage dealt by an addon through the API. */
        CUSTOM
    }

    private final ActiveMob mob;
    private final Cause cause;
    private final boolean critical;
    private double damage;

    public DungeonMobDamageEvent(@NotNull Player player, @NotNull ActiveMob mob, double damage, boolean critical, @NotNull Cause cause) {
        super(player);
        this.mob = mob;
        this.damage = damage;
        this.critical = critical;
        this.cause = cause;
    }

    public @NotNull ActiveMob getMob() {
        return mob;
    }

    public @NotNull Cause getCause() {
        return cause;
    }

    public boolean isCritical() {
        return critical;
    }

    public double getDamage() {
        return damage;
    }

    public void setDamage(double damage) {
        this.damage = Math.max(0, damage);
    }

    private boolean cancelled;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    private static final HandlerList HANDLERS = new HandlerList();

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
