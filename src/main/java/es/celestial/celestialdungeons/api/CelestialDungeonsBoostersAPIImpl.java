package es.celestial.celestialdungeons.api;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.iapi.ICelestialDungeonsBoostersAPI;
import es.celestial.celestialdungeons.manager.BoosterManager.Booster;
import es.celestial.celestialdungeons.manager.BoosterManager.BoosterType;

import java.util.Map;
import java.util.UUID;

/**
 * Implementation of Boosters API
 */
public class CelestialDungeonsBoostersAPIImpl implements ICelestialDungeonsBoostersAPI {

    private final CelestialDungeons plugin;

    public CelestialDungeonsBoostersAPIImpl(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public void activateBooster(UUID playerId, BoosterType type, double multiplier, long durationSeconds) {
        plugin.getBoosterManager().activateBooster(playerId, type, multiplier, durationSeconds);
    }

    @Override
    public void removeBooster(UUID playerId, BoosterType type) {
        plugin.getBoosterManager().removeBooster(playerId, type);
    }

    @Override
    public double getXPMultiplier(UUID playerId) {
        return plugin.getBoosterManager().getXPMultiplier(playerId);
    }

    @Override
    public double getDamageMultiplier(UUID playerId) {
        return plugin.getBoosterManager().getDamageMultiplier(playerId);
    }

    @Override
    public double getCurrencyMultiplier(UUID playerId) {
        return plugin.getBoosterManager().getCurrencyMultiplier(playerId);
    }

    @Override
    public double getDropRateMultiplier(UUID playerId) {
        return plugin.getBoosterManager().getDropRateMultiplier(playerId);
    }

    @Override
    public Map<BoosterType, Booster> getActiveBoosters(UUID playerId) {
        return plugin.getBoosterManager().getActiveBoosters(playerId);
    }

    @Override
    public boolean hasBooster(UUID playerId, BoosterType type) {
        return plugin.getBoosterManager().hasBooster(playerId, type);
    }
}
