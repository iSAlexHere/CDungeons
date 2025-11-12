package es.celestial.celestialdungeons.iapi.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Event called when a player changes zone stage
 */
public class CelestialDungeonsChangeZoneStageEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final String zoneId;
    private final int oldStage;
    private final int newStage;

    public CelestialDungeonsChangeZoneStageEvent(Player player, String zoneId, int oldStage, int newStage) {
        this.player = player;
        this.zoneId = zoneId;
        this.oldStage = oldStage;
        this.newStage = newStage;
    }

    public Player getPlayer() {
        return player;
    }

    public String getZoneId() {
        return zoneId;
    }

    public int getOldStage() {
        return oldStage;
    }

    public int getNewStage() {
        return newStage;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
