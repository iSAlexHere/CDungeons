package es.celestial.celestialdungeons.iapi.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Event called when currency is added to a player
 */
public class CelestialDungeonsCurrencyAddEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled = false;

    private final Player player;
    private final String currencyType;
    private double amount;
    private final String reason;

    public CelestialDungeonsCurrencyAddEvent(Player player, String currencyType, double amount, String reason) {
        this.player = player;
        this.currencyType = currencyType;
        this.amount = amount;
        this.reason = reason;
    }

    public Player getPlayer() {
        return player;
    }

    public String getCurrencyType() {
        return currencyType;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getReason() {
        return reason;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
