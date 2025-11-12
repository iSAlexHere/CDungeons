package es.celestial.celestialdungeons.listener;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.model.ZoneSession;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.UUID;

/**
 * Listener for zone-related events
 */
public class ZoneListener implements Listener {

    private final CelestialDungeons plugin;

    public ZoneListener(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Check if player is in a zone
        if (!plugin.getZoneManager().isInZone(playerId)) {
            return;
        }

        ZoneSession session = plugin.getZoneManager().getPlayerSession(playerId);
        if (session == null) {
            return;
        }

        // Check if teleporting out of zone world
        if (!event.getTo().getWorld().equals(event.getFrom().getWorld())) {
            // Player is teleporting to another world while in zone
            // Auto-leave zone
            plugin.getZoneManager().leaveZone(player);
        }
    }
}
