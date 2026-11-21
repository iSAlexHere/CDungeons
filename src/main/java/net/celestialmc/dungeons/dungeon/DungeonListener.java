package net.celestialmc.dungeons.dungeon;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonLeaveEvent;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/** Player-side rules while inside a zone. */
public final class DungeonListener implements Listener {

    private final CelestialDungeons plugin;

    public DungeonListener(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        DungeonSession session = plugin.dungeons().session(player);
        if (session == null) return;
        if (session.dungeon().spawn() == null || !session.dungeon().spawn().world().equals(player.getWorld().getName())) {
            plugin.dungeons().leave(player, DungeonLeaveEvent.Reason.LEFT_AREA, false);
        }
    }

    /** Dying inside a zone sends the player back to the zone spawn; the session and their mobs stay. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawn(PlayerRespawnEvent event) {
        DungeonSession session = plugin.dungeons().session(event.getPlayer());
        if (session == null) return;
        Location spawn = session.dungeon().spawnLocation();
        if (spawn != null) event.setRespawnLocation(spawn);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player && plugin.dungeons().session(player) != null
                && plugin.getConfig().getBoolean("dungeon.disable-hunger", true)
                && event.getFoodLevel() < player.getFoodLevel()) {
            event.setCancelled(true);
        }
    }
}
