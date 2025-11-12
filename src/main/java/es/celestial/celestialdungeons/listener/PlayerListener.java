package es.celestial.celestialdungeons.listener;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.database.DatabaseManager.PlayerData;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * Listener for player events
 */
public class PlayerListener implements Listener {

    private final CelestialDungeons plugin;

    public PlayerListener(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Load player data
        PlayerData data = plugin.getDatabaseManager().loadPlayerData(playerId);
        data.setName(player.getName());
        data.setLastSeen(System.currentTimeMillis());
        plugin.getDatabaseManager().savePlayerData(data);

        // Update XP bar
        plugin.getXpBarManager().updateXPBar(player);

        // Load message data
        MessageUtil.load();

        Logger.debug("Player " + player.getName() + " joined (Level: " + data.getLevel() + ")");
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Leave zone if in one
        if (plugin.getZoneManager().isInZone(playerId)) {
            plugin.getZoneManager().leaveZone(player);
        }

        // Save player data
        PlayerData data = plugin.getLevelingManager().getPlayerData(playerId);
        if (data != null) {
            data.setLastSeen(System.currentTimeMillis());
            plugin.getDatabaseManager().savePlayerData(data);
        }

        // Clear caches
        plugin.getLevelingManager().clearCache(playerId);
        plugin.getCurrencyManager().clearCache(playerId);
        plugin.getEnchantManager().clearCache(playerId);
        plugin.getBoosterManager().clearBoosters(playerId);
        plugin.getCrystalManager().clearCache(playerId);

        Logger.debug("Player " + player.getName() + " quit");
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        // Check if player right-clicked with an item
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        if (item == null || !item.hasItemMeta()) {
            return;
        }

        // Check if it's a companion egg
        if (item.getItemMeta().hasDisplayName() &&
            item.getItemMeta().getDisplayName().contains("Companion Egg")) {

            event.setCancelled(true);

            // Try to open the egg
            plugin.getCompanionManager().openCompanionEgg(player, item);
        }
    }
}
