package net.celestialmc.dungeons.api.event;

import net.celestialmc.dungeons.enchant.Enchant;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/** Fired before a player buys enchant levels. The total cost can be changed (discount perks) or the purchase cancelled. */
public class EnchantUpgradeEvent extends PlayerEvent implements Cancellable {

    private final Enchant enchant;
    private final int oldLevel;
    private final int newLevel;
    private double cost;

    public EnchantUpgradeEvent(@NotNull Player player, @NotNull Enchant enchant, int oldLevel, int newLevel, double cost) {
        super(player);
        this.enchant = enchant;
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
        this.cost = cost;
    }

    public @NotNull Enchant getEnchant() {
        return enchant;
    }

    public int getOldLevel() {
        return oldLevel;
    }

    public int getNewLevel() {
        return newLevel;
    }

    /** Total price for all levels being bought, in {@link Enchant#currency()}. */
    public double getCost() {
        return cost;
    }

    /** The purchase fails if the player cannot afford the new cost. */
    public void setCost(double cost) {
        this.cost = Math.max(0, cost);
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
