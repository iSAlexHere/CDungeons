package es.celestial.celestialdungeons.iapi.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;

/**
 * Event called when a player swings a custom sword
 */
public class CelestialDungeonsSwingSwordEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled = false;

    private final Player player;
    private final ItemStack sword;
    private final String swordId;
    private double damage;

    public CelestialDungeonsSwingSwordEvent(Player player, ItemStack sword, String swordId, double damage) {
        this.player = player;
        this.sword = sword;
        this.swordId = swordId;
        this.damage = damage;
    }

    public Player getPlayer() {
        return player;
    }

    public ItemStack getSword() {
        return sword;
    }

    public String getSwordId() {
        return swordId;
    }

    public double getDamage() {
        return damage;
    }

    public void setDamage(double damage) {
        this.damage = damage;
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
