package es.celestial.celestialdungeons.event;

import es.celestial.celestialdungeons.model.Zone;
import es.celestial.celestialdungeons.model.ZoneSession;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

/**
 * Event fired when a zone stage is completed
 */
public class ZoneStageCompleteEvent extends CelestialDungeonsEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final Zone zone;
    private final ZoneSession session;
    private final int completedStage;
    private final int nextStage;

    public ZoneStageCompleteEvent(Player player, Zone zone, ZoneSession session, int completedStage, int nextStage) {
        this.player = player;
        this.zone = zone;
        this.session = session;
        this.completedStage = completedStage;
        this.nextStage = nextStage;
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

    public int getCompletedStage() {
        return completedStage;
    }

    public int getNextStage() {
        return nextStage;
    }

    public boolean hasNextStage() {
        return nextStage >= 0;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
