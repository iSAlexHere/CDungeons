package es.celestial.celestialdungeons.iapi;

import es.celestial.celestialdungeons.model.Zone;
import es.celestial.celestialdungeons.model.ZoneSession;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.UUID;

/**
 * Interface for Zones API
 */
public interface ICelestialDungeonsZonesAPI {

    /**
     * Get zone by ID
     */
    Zone getZone(String zoneId);

    /**
     * Get all zones
     */
    Collection<Zone> getAllZones();

    /**
     * Join a zone
     */
    boolean joinZone(Player player, String zoneId);

    /**
     * Leave current zone
     */
    boolean leaveZone(Player player);

    /**
     * Check if player is in a zone
     */
    boolean isInZone(UUID playerId);

    /**
     * Get player's current zone session
     */
    ZoneSession getPlayerZoneSession(UUID playerId);

    /**
     * Register a new zone
     */
    void registerZone(Zone zone);
}
