package es.celestial.celestialdungeons.api;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.iapi.ICelestialDungeonsEnchantAPI;
import es.celestial.celestialdungeons.model.CustomEnchant;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Implementation of Enchant API
 */
public class CelestialDungeonsEnchantAPIImpl implements ICelestialDungeonsEnchantAPI {

    private final CelestialDungeons plugin;

    public CelestialDungeonsEnchantAPIImpl(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public CustomEnchant getEnchant(String enchantId) {
        return plugin.getEnchantManager().getEnchant(enchantId);
    }

    @Override
    public Collection<CustomEnchant> getAllEnchants() {
        return plugin.getEnchantManager().getAllEnchants();
    }

    @Override
    public int getEnchantLevel(UUID playerId, String enchantId) {
        return plugin.getEnchantManager().getEnchantLevel(playerId, enchantId);
    }

    @Override
    public void setEnchantLevel(UUID playerId, String enchantId, int level) {
        plugin.getEnchantManager().setEnchantLevel(playerId, enchantId, level);
    }

    @Override
    public void addEnchantLevel(UUID playerId, String enchantId, int levels) {
        plugin.getEnchantManager().addEnchantLevel(playerId, enchantId, levels);
    }

    @Override
    public boolean checkActivation(UUID playerId, String enchantId) {
        return plugin.getEnchantManager().checkActivation(playerId, enchantId);
    }

    @Override
    public Map<String, Integer> getPlayerEnchants(UUID playerId) {
        return plugin.getEnchantManager().getPlayerEnchants(playerId);
    }

    @Override
    public void registerEnchant(CustomEnchant enchant) {
        plugin.getEnchantManager().registerEnchant(enchant);
    }
}
