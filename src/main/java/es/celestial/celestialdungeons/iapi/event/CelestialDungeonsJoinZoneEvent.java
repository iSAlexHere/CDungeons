package es.celestial.celestialdungeons.iapi.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Event called when a player joins a zone
 */
public class CelestialDungeonsJoinZoneEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled = false;

    private final Player player;
    private final String zoneId;
    private final String sessionId;

    public CelestialDungeonsJoinZoneEvent(Player player, String zoneId, String sessionId) {
        this.player = player;
        this.zoneId = zoneId;
        this.sessionId = sessionId;
    }

    public Player getPlayer() {
        return player;
    }

    public String getZoneId() {
        return zoneId;
    }

    public String getSessionId() {
        return sessionId;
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
