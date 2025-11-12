package es.celestial.celestialdungeons.api;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.iapi.ICelestialDungeonsSwordAPI;
import es.celestial.celestialdungeons.model.CustomSword;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;

/**
 * Implementation of Sword API
 */
public class CelestialDungeonsSwordAPIImpl implements ICelestialDungeonsSwordAPI {

    private final CelestialDungeons plugin;

    public CelestialDungeonsSwordAPIImpl(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public CustomSword getSword(String swordId) {
        return plugin.getSwordManager().getSword(swordId);
    }

    @Override
    public Collection<CustomSword> getAllSwords() {
        return plugin.getSwordManager().getAllSwords();
    }

    @Override
    public void giveSword(Player player, String swordId) {
        plugin.getSwordManager().giveSword(player, swordId);
    }

    @Override
    public CustomSword getSwordFromItem(ItemStack item) {
        return plugin.getSwordManager().getSwordFromItem(item);
    }

    @Override
    public boolean isCustomSword(ItemStack item) {
        return plugin.getSwordManager().isCustomSword(item);
    }

    @Override
    public double getSwordDamage(Player player, CustomSword sword) {
        return plugin.getSwordManager().getSwordDamage(player, sword);
    }

    @Override
    public double getPlayerSwordDamage(Player player) {
        return plugin.getSwordManager().getPlayerSwordDamage(player);
    }

    @Override
    public void registerSword(CustomSword sword) {
        plugin.getSwordManager().registerSword(sword);
    }
}
