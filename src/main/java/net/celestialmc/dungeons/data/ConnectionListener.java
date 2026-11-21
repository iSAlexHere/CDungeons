package net.celestialmc.dungeons.data;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonLeaveEvent;
import net.celestialmc.dungeons.dungeon.Dungeon;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;

/** Drives the profile lifecycle: async preload, activation on join, ordered teardown on quit. */
public final class ConnectionListener implements Listener {

    private final CelestialDungeons plugin;

    public ConnectionListener(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    /** Runs on the login thread, so blocking on the database here never touches the main thread. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
        if (!plugin.data().preload(event.getUniqueId(), event.getName())) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, plugin.messages().get("general.data-load-failed"));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerData data = plugin.data().activate(player);
        if (data == null) {
            // No (or stale) profile: playing without one would lose or roll back progress.
            player.kick(plugin.messages().get("general.data-load-failed"));
            return;
        }
        setup(player, data);
    }

    /** Shared by joins and by players already online when the plugin enables. */
    public void setup(Player player, PlayerData data) {
        if (plugin.getConfig().getBoolean("sword.give-on-join", true)) plugin.swords().ensure(player);
        if (!plugin.getConfig().getBoolean("dungeon.rejoin-last-zone", true) || data.lastZone() == null) return;
        // One tick later, once the join has fully completed, so the teleport is not overridden.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || plugin.dungeons().session(player) != null) return;
            Dungeon dungeon = plugin.dungeons().get(data.lastZone());
            if (dungeon != null && dungeon.isReady() && plugin.dungeons().isUnlocked(data, dungeon)) {
                plugin.dungeons().enter(player, dungeon);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        // Order matters: tear down everything that can still change the profile, then snapshot and save it.
        plugin.dungeons().leave(player, DungeonLeaveEvent.Reason.QUIT, false);
        plugin.autofight().disable(player.getUniqueId());
        plugin.scoreboards().remove(player);
        plugin.rewards().clear(player.getUniqueId());
        plugin.combat().forget(player.getUniqueId());
        plugin.permissions().invalidate(player.getUniqueId());
        plugin.data().unload(player);
    }

    /** Addons that disable (or are reloaded) must not leave dangling providers or enchants behind. */
    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        if (event.getPlugin() == plugin) return;
        plugin.multipliers().unregisterAll(event.getPlugin());
        plugin.enchants().unregisterAll(event.getPlugin());
    }
}
