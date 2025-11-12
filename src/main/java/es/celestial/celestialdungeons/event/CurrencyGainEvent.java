package es.celestial.celestialdungeons.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

/**
 * Event fired when a player gains currency
 */
public class CurrencyGainEvent extends CelestialDungeonsEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled = false;

    private final Player player;
    private final String currencyType;
    private double amount;

    public CurrencyGainEvent(Player player, String currencyType, double amount) {
        this.player = player;
        this.currencyType = currencyType;
        this.amount = amount;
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
