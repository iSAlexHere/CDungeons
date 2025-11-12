package es.celestial.celestialdungeons.iapi.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Event called when an enchantment tries to proc/activate
 */
public class CelestialDungeonsEnchantTryProcEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled = false;

    private final Player player;
    private final String enchantId;
    private final int level;
    private double chance;
    private boolean willProc;

    public CelestialDungeonsEnchantTryProcEvent(Player player, String enchantId, int level, double chance, boolean willProc) {
        this.player = player;
        this.enchantId = enchantId;
        this.level = level;
        this.chance = chance;
        this.willProc = willProc;
    }

    public Player getPlayer() {
        return player;
    }

    public String getEnchantId() {
        return enchantId;
    }

    public int getLevel() {
        return level;
    }

    public double getChance() {
        return chance;
    }

    public void setChance(double chance) {
        this.chance = chance;
    }

    public boolean willProc() {
        return willProc;
    }

    public void setWillProc(boolean willProc) {
        this.willProc = willProc;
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
