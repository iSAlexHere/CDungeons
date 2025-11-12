package es.celestial.celestialdungeons.iapi;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.UUID;

/**
 * Interface for GUIs API
 */
public interface ICelestialDungeonsGuisAPI {

    /**
     * Open zones GUI
     */
    void openZonesGui(Player player);

    /**
     * Open boosters GUI
     */
    void openBoostersGui(Player player);

    /**
     * Check if player has GUI open
     */
    boolean hasGuiOpen(UUID playerId);

    /**
     * Get open GUI type
     */
    String getOpenGuiType(UUID playerId);

    /**
     * Close GUI for player
     */
    void closeGui(UUID playerId);

    /**
     * Create item with name and lore
     */
    ItemStack createItem(Material material, String name, List<String> lore);
}
