package es.celestial.celestialdungeons.api;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.iapi.ICelestialDungeonsGuisAPI;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.UUID;

/**
 * Implementation of GUIs API
 */
public class CelestialDungeonsGuisAPIImpl implements ICelestialDungeonsGuisAPI {

    private final CelestialDungeons plugin;

    public CelestialDungeonsGuisAPIImpl(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public void openZonesGui(Player player) {
        plugin.getGuiManager().openZonesGui(player);
    }

    @Override
    public void openBoostersGui(Player player) {
        plugin.getGuiManager().openBoostersGui(player);
    }

    @Override
    public boolean hasGuiOpen(UUID playerId) {
        return plugin.getGuiManager().hasGuiOpen(playerId);
    }

    @Override
    public String getOpenGuiType(UUID playerId) {
        return plugin.getGuiManager().getOpenGuiType(playerId);
    }

    @Override
    public void closeGui(UUID playerId) {
        plugin.getGuiManager().closeGui(playerId);
    }

    @Override
    public ItemStack createItem(Material material, String name, List<String> lore) {
        return plugin.getGuiManager().createItem(material, name, lore);
    }
}
