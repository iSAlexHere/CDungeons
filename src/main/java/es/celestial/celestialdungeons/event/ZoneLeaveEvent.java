package es.celestial.celestialdungeons.event;

import es.celestial.celestialdungeons.model.Zone;
import es.celestial.celestialdungeons.model.ZoneSession;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

/**
 * Event fired when a player leaves a zone
 */
public class ZoneLeaveEvent extends CelestialDungeonsEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final Zone zone;
    private final ZoneSession session;

    public ZoneLeaveEvent(Player player, Zone zone, ZoneSession session) {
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
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
