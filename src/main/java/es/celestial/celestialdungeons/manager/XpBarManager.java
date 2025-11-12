package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.storage.data.EdPlayer;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Manager for XP bar display (showing sword leveling progress)
 */
public class XpBarManager {

    private final CelestialDungeons plugin;
    private boolean showSwordLevel;

    public XpBarManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.showSwordLevel = plugin.getConfig().getBoolean("sword-leveling.show-in-xp-bar", true);
        startUpdateTask();
    }

    /**
     * Load XP bar data
     */
    public void load() {
        this.showSwordLevel = plugin.getConfig().getBoolean("sword-leveling.show-in-xp-bar", true);
        Logger.debug("XpBarManager loaded");
    }

    /**
     * Reload XP bar data
     */
    public void reload() {
        this.showSwordLevel = plugin.getConfig().getBoolean("sword-leveling.show-in-xp-bar", true);
        Logger.debug("XpBarManager reloaded");
    }

    /**
     * Update player XP bar with sword leveling progress
     */
    public void updateXPBar(Player player) {
        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return;

        if (showSwordLevel) {
            // Show sword level and progress
            int swordLevel = edPlayer.getSwordLevel();
            double swordExp = edPlayer.getSwordExp();
            double requiredExp = plugin.getToolExpManager().getRequiredExp(swordLevel);

            // Set level display (sword level)
            player.setLevel(swordLevel);

            // Set XP bar progress
            float progress = (float) (swordExp / requiredExp);
            player.setExp(Math.max(0, Math.min(1.0f, progress)));
        } else {
            // Show player level and XP
            int level = edPlayer.getLevel();
            double xp = edPlayer.getXp();

            player.setLevel(level);
            player.setExp(0.5f); // TODO: Calculate actual progress when getRequiredXP is implemented
        }
    }

    /**
     * Clear XP bar
     */
    public void clearXPBar(Player player) {
        player.setLevel(0);
        player.setExp(0);
    }

    /**
     * Refresh XP bar for all online players
     */
    public void refreshAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            updateXPBar(player);
        }
        Logger.debug("Refreshed XP bars for all online players");
    }

    /**
     * Start XP bar update task
     */
    private void startUpdateTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                updateXPBar(player);
            }
        }, 40L, 40L); // Every 2 seconds

        Logger.debug("XP Bar update task started");
    }
}
