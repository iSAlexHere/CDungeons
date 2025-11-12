package es.celestial.celestialdungeons.event;

import es.celestial.celestialdungeons.model.Zone;
import es.celestial.celestialdungeons.model.ZoneSession;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

/**
 * Event fired when a player joins a zone
 */
public class ZoneJoinEvent extends CelestialDungeonsEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled = false;

    private final Player player;
    private final Zone zone;
    private final ZoneSession session;

    public ZoneJoinEvent(Player player, Zone zone, ZoneSession session) {
        this.player = player;
        this.zone = zone;
        this.session = session;
    }

    public Player getPlayer() {
        return player;
    }

    public Zone getZone() {
        return zone;
    }

    public ZoneSession getSession() {
        return session;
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
