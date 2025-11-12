package es.celestial.celestialdungeons.iapi.event;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Event called when a dungeon mob dies
 */
public class CelestialDungeonsMobDeathEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final LivingEntity entity;
    private final String mobId;
    private final Player killer;
    private final String zoneId;
    private double xpReward;
    private boolean dropItems;

    public CelestialDungeonsMobDeathEvent(LivingEntity entity, String mobId, Player killer, String zoneId, double xpReward) {
        this.entity = entity;
        this.mobId = mobId;
        this.killer = killer;
        this.zoneId = zoneId;
        this.xpReward = xpReward;
        this.dropItems = true;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public String getMobId() {
        return mobId;
    }

    public Player getKiller() {
        return killer;
    }

    public String getZoneId() {
        return zoneId;
    }

    public double getXpReward() {
        return xpReward;
    }

    public void setXpReward(double xpReward) {
        this.xpReward = xpReward;
    }

    public boolean shouldDropItems() {
        return dropItems;
    }

    public void setDropItems(boolean dropItems) {
        this.dropItems = dropItems;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
