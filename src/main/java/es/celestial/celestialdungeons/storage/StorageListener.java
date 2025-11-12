package es.celestial.celestialdungeons.storage;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.storage.data.EdPlayer;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Listener for storage-related events
 */
public class StorageListener implements Listener {

    private final CelestialDungeons plugin;
    private final StorageManager storageManager;

    public StorageListener(CelestialDungeons plugin, StorageManager storageManager) {
        this.plugin = plugin;
        this.storageManager = storageManager;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Load player data asynchronously
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            EdPlayer edPlayer = storageManager.loadPlayer(player.getUniqueId(), player.getName());
            edPlayer.setLastSeen(System.currentTimeMillis());

            Logger.debug("Loaded data for player: " + player.getName());
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // Save and unload player data asynchronously
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            storageManager.unloadPlayer(player.getUniqueId());

            Logger.debug("Saved and unloaded data for player: " + player.getName());
        });
    }
}
