package es.celestial.celestialdungeons.api;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.iapi.ICelestialDungeonsCurrencyAPI;

import java.util.Map;
import java.util.UUID;

/**
 * Implementation of Currency API
 */
public class CelestialDungeonsCurrencyAPIImpl implements ICelestialDungeonsCurrencyAPI {

    private final CelestialDungeons plugin;

    public CelestialDungeonsCurrencyAPIImpl(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public double getCurrency(UUID playerId, String currencyType) {
        return plugin.getCurrencyManager().getCurrency(playerId, currencyType);
    }

    @Override
    public void setCurrency(UUID playerId, String currencyType, double amount) {
        plugin.getCurrencyManager().setCurrency(playerId, currencyType, amount);
    }

    @Override
    public void addCurrency(UUID playerId, String currencyType, double amount) {
        plugin.getCurrencyManager().addCurrency(playerId, currencyType, amount);
    }

    @Override
    public boolean removeCurrency(UUID playerId, String currencyType, double amount) {
        return plugin.getCurrencyManager().removeCurrency(playerId, currencyType, amount);
    }

    @Override
    public boolean hasCurrency(UUID playerId, String currencyType, double amount) {
        return plugin.getCurrencyManager().hasCurrency(playerId, currencyType, amount);
    }

    @Override
    public Map<String, Double> getAllCurrencies(UUID playerId) {
        return plugin.getCurrencyManager().getAllCurrencies(playerId);
    }
}
