package net.celestialmc.dungeons.api.event;

import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.mob.ActiveMob;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

import org.jetbrains.annotations.Nullable;

/**
 * Fired when a chance-based enchant has rolled successfully, before its effect runs.
 * The value (result of the enchant's value formula) can be changed.
 */
public class EnchantProcEvent extends PlayerEvent implements Cancellable {

    private final Enchant enchant;
    private final int level;
    private final ActiveMob mob;
    private double value;

    public EnchantProcEvent(@NotNull Player player, @NotNull Enchant enchant, int level, double value, @Nullable ActiveMob mob) {
        super(player);
        this.enchant = enchant;
        this.level = level;
        this.value = value;
        this.mob = mob;
    }

    public @NotNull Enchant getEnchant() {
        return enchant;
    }

    public int getLevel() {
        return level;
    }

    /** The mob that was hit or killed. */
    public @Nullable ActiveMob getMob() {
        return mob;
    }

    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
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
