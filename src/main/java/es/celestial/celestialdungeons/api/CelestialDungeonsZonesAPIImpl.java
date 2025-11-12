package es.celestial.celestialdungeons.api;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.iapi.ICelestialDungeonsZonesAPI;
import es.celestial.celestialdungeons.model.Zone;
import es.celestial.celestialdungeons.model.ZoneSession;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.UUID;

/**
 * Implementation of Zones API
 */
public class CelestialDungeonsZonesAPIImpl implements ICelestialDungeonsZonesAPI {

    private final CelestialDungeons plugin;

    public CelestialDungeonsZonesAPIImpl(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public Zone getZone(String zoneId) {
        return plugin.getZoneManager().getZone(zoneId);
    }

    @Override
    public Collection<Zone> getAllZones() {
        return plugin.getZoneManager().getAllZones();
    }

    @Override
    public boolean joinZone(Player player, String zoneId) {
        return plugin.getZoneManager().joinZone(player, zoneId);
    }

    @Override
    public boolean leaveZone(Player player) {
        return plugin.getZoneManager().leaveZone(player);
    }

    @Override
    public boolean isInZone(UUID playerId) {
        return plugin.getZoneManager().isInZone(playerId);
    }

    @Override
    public ZoneSession getPlayerZoneSession(UUID playerId) {
        return plugin.getZoneManager().getPlayerSession(playerId);
    }

    @Override
    public void registerZone(Zone zone) {
        plugin.getZoneManager().registerZone(zone);
    }
}
