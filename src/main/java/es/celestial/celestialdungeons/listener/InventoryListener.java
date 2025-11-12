package es.celestial.celestialdungeons.listener;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.model.Zone;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Listener for inventory events (GUI clicks)
 */
public class InventoryListener implements Listener {

    private final CelestialDungeons plugin;

    public InventoryListener(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();

        // Check if player has GUI open
        if (!plugin.getGuiManager().hasGuiOpen(player.getUniqueId())) {
            return;
        }

        // Cancel click
        event.setCancelled(true);

        String guiType = plugin.getGuiManager().getOpenGuiType(player.getUniqueId());
        ItemStack clickedItem = event.getCurrentItem();

        if (clickedItem == null || !clickedItem.hasItemMeta()) {
            return;
        }

        // Handle based on GUI type
        if ("zones".equals(guiType)) {
            handleZonesGuiClick(player, clickedItem);
        } else if ("boosters".equals(guiType)) {
            handleBoostersGuiClick(player, clickedItem);
        } else if ("rebirth".equals(guiType)) {
            handleRebirthGuiClick(player, clickedItem, event.getSlot());
        }
    }

    /**
     * Handle zones GUI click
     */
    private void handleZonesGuiClick(Player player, ItemStack item) {
        String itemName = item.getItemMeta().getDisplayName();

        // Find zone by display name
        for (Zone zone : plugin.getZoneManager().getAllZones()) {
            String zoneName = plugin.getConfigManager().getZonesConfig()
                .getString("zones." + zone.getId() + ".display-name", zone.getId());

            if (itemName.contains(zoneName)) {
                // Close GUI
                player.closeInventory();
                plugin.getGuiManager().closeGui(player.getUniqueId());

                // Join zone
                plugin.getZoneManager().joinZone(player, zone.getId());

                Logger.debug(player.getName() + " clicked zone: " + zone.getId());
                return;
            }
        }
    }

    /**
     * Handle boosters GUI click
     */
    private void handleBoostersGuiClick(Player player, ItemStack item) {
        // Boosters GUI is read-only, just close
        player.closeInventory();
        plugin.getGuiManager().closeGui(player.getUniqueId());
    }

    /**
     * Handle rebirth GUI click
     */
    private void handleRebirthGuiClick(Player player, ItemStack item, int slot) {
        es.celestial.celestialdungeons.storage.data.EdPlayer edPlayer =
            plugin.getStorageManager().getPlayer(player.getUniqueId());

        if (edPlayer == null) return;

        // Info item (slot 4) - do nothing
        if (slot == 4) {
            return;
        }

        // Rebirth button (slot 13)
        if (slot == 13) {
            double required = plugin.getRebirthManager().getMoneyRequired(edPlayer.getRebirths());
            double current = edPlayer.getCurrency("money");

            if (current >= required) {
                // Perform rebirth
                player.closeInventory();
                plugin.getGuiManager().closeGui(player.getUniqueId());
                plugin.getRebirthManager().performRebirth(player);

                Logger.debug(player.getName() + " performed rebirth from GUI");
            }
            return;
        }

        // Upgrade items (slots 20-23)
        String upgradeType = null;
        if (slot == 20) upgradeType = "souls";
        else if (slot == 21) upgradeType = "essence";
        else if (slot == 22) upgradeType = "enchant";
        else if (slot == 23) upgradeType = "damage";

        if (upgradeType != null) {
            int cost = plugin.getRebirthManager().getUpgradeCost(upgradeType, edPlayer.getRebirthUpgrade(upgradeType));

            if (edPlayer.getRebirthPoints() >= cost) {
                // Purchase upgrade
                plugin.getRebirthManager().purchaseUpgrade(player, edPlayer, upgradeType);

                // Refresh GUI
                player.closeInventory();
                plugin.getGuiManager().closeGui(player.getUniqueId());
                plugin.getGuiManager().openRebirthGui(player);

                Logger.debug(player.getName() + " purchased upgrade: " + upgradeType);
            }
        }
    }
}
