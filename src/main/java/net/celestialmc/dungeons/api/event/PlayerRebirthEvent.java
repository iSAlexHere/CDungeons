package net.celestialmc.dungeons.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/** Fired before a rebirth is applied. Cancel it to block the rebirth, or change the points awarded. */
public class PlayerRebirthEvent extends PlayerEvent implements Cancellable {

    private final int oldRebirths;
    private final int newRebirths;
    private final boolean automatic;
    private double points;

    public PlayerRebirthEvent(@NotNull Player player, int oldRebirths, int newRebirths, double points, boolean automatic) {
        super(player);
        this.oldRebirths = oldRebirths;
        this.newRebirths = newRebirths;
        this.points = points;
        this.automatic = automatic;
    }

    public int getOldRebirths() {
        return oldRebirths;
    }

    public int getNewRebirths() {
        return newRebirths;
    }

    /** @return true when triggered by auto-rebirth rather than the command/menu */
    public boolean isAutomatic() {
        return automatic;
    }

    public double getPoints() {
        return points;
    }

    public void setPoints(double points) {
        this.points = Math.max(0, points);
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
