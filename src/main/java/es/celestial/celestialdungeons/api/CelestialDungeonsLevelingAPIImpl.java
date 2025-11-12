package es.celestial.celestialdungeons.api;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.iapi.ICelestialDungeonsLevelingAPI;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Implementation of Leveling API
 */
public class CelestialDungeonsLevelingAPIImpl implements ICelestialDungeonsLevelingAPI {

    private final CelestialDungeons plugin;

    public CelestialDungeonsLevelingAPIImpl(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public int getPlayerLevel(UUID playerId) {
        return plugin.getLevelingManager().getLevel(playerId);
    }

    @Override
    public double getPlayerXP(UUID playerId) {
        return plugin.getLevelingManager().getXP(playerId);
    }

    @Override
    public void addXP(Player player, double amount) {
        plugin.getLevelingManager().addXP(player, amount);
    }

    @Override
    public void removeXP(UUID playerId, double amount) {
        plugin.getLevelingManager().removeXP(playerId, amount);
    }

    @Override
    public void setPlayerLevel(UUID playerId, int level) {
        plugin.getLevelingManager().setLevel(playerId, level);
    }

    @Override
    public void setPlayerXP(UUID playerId, double xp) {
        plugin.getLevelingManager().setXP(playerId, xp);
    }

    @Override
    public double getRequiredXP(int level) {
        return plugin.getLevelingManager().getRequiredXP(level);
    }

    @Override
    public double getXPProgress(UUID playerId) {
        return plugin.getLevelingManager().getXPProgress(playerId);
    }

    @Override
    public boolean isMaxLevel(UUID playerId) {
        return plugin.getLevelingManager().isMaxLevel(playerId);
    }
}
