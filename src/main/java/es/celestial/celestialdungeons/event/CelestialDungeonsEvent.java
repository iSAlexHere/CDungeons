package es.celestial.celestialdungeons.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Base class for all CelestialDungeons events
 */
public abstract class CelestialDungeonsEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    public CelestialDungeonsEvent() {
        super();
    }

    public CelestialDungeonsEvent(boolean isAsync) {
        super(isAsync);
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
