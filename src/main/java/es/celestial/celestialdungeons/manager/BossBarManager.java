package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.model.MobInstance;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manager for boss bars
 */
public class BossBarManager {

    private final CelestialDungeons plugin;
    private final Map<UUID, BossBar> mobBossBars;
    private final Map<UUID, BossBar> playerBossBars;

    public BossBarManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.mobBossBars = new HashMap<>();
        this.playerBossBars = new HashMap<>();
        startUpdateTask();
    }

    /**
     * Load boss bar data
     */
    public void load() {
        Logger.debug("BossBarManager loaded");
    }

    /**
     * Reload boss bar data
     */
    public void reload() {
        Logger.debug("BossBarManager reloaded");
    }

    /**
     * Show mob health boss bar
     */
    public void showMobHealth(Player player, MobInstance mob) {
        UUID playerId = player.getUniqueId();

        // Remove existing boss bar
        if (mobBossBars.containsKey(playerId)) {
            mobBossBars.get(playerId).removePlayer(player);
            mobBossBars.remove(playerId);
        }

        // Get rarity color and display
        String rarityDisplay = mob.getMobType().getRarity().getDisplayName();

        // Create title with rarity
        String title = MessageUtil.colorize(rarityDisplay + " &c" + mob.getMobType().getDisplayName() +
            " &7- &c" + (int) mob.getCurrentHealth() + "&7/&c" + (int) mob.getMaxHealth() + " HP");

        // Set color based on health percentage
        BarColor color = getHealthColor(mob.getHealthPercentage());
        BarStyle style = mob.getMobType().isBoss() ? BarStyle.SEGMENTED_10 : BarStyle.SOLID;

        BossBar bossBar = Bukkit.createBossBar(title, color, style);
        bossBar.setProgress(mob.getHealthPercentage() / 100.0);
        bossBar.addPlayer(player);

        mobBossBars.put(playerId, bossBar);
    }

    /**
     * Update mob health boss bar
     */
    public void updateMobHealth(Player player, MobInstance mob) {
        UUID playerId = player.getUniqueId();

        if (!mobBossBars.containsKey(playerId)) {
            showMobHealth(player, mob);
            return;
        }

        BossBar bossBar = mobBossBars.get(playerId);

        // Get rarity color and display
        String rarityDisplay = mob.getMobType().getRarity().getDisplayName();

        String title = MessageUtil.colorize(rarityDisplay + " &c" + mob.getMobType().getDisplayName() +
            " &7- &c" + (int) mob.getCurrentHealth() + "&7/&c" + (int) mob.getMaxHealth() + " HP");

        bossBar.setTitle(title);
        bossBar.setColor(getHealthColor(mob.getHealthPercentage()));
        bossBar.setProgress(Math.max(0, Math.min(1.0, mob.getHealthPercentage() / 100.0)));
    }

    /**
     * Hide mob health boss bar
     */
    public void hideMobHealth(Player player) {
        UUID playerId = player.getUniqueId();

        if (mobBossBars.containsKey(playerId)) {
            mobBossBars.get(playerId).removePlayer(player);
            mobBossBars.remove(playerId);
        }
    }

    /**
     * Show zone progress boss bar
     */
    public void showZoneProgress(Player player, String zoneName, int currentStage, int totalStages) {
        UUID playerId = player.getUniqueId();

        // Remove existing boss bar
        if (playerBossBars.containsKey(playerId)) {
            playerBossBars.get(playerId).removePlayer(player);
        }

        // Create new boss bar
        double progress = (double) currentStage / totalStages;
        String title = MessageUtil.colorize("&e" + zoneName + " &7- Stage " + currentStage + "/" + totalStages);

        BossBar bossBar = Bukkit.createBossBar(title, BarColor.YELLOW, BarStyle.SEGMENTED_10);
        bossBar.setProgress(Math.max(0, Math.min(1.0, progress)));
        bossBar.addPlayer(player);

        playerBossBars.put(playerId, bossBar);
    }

    /**
     * Update zone progress boss bar
     */
    public void updateZoneProgress(Player player, String zoneName, int currentStage, int totalStages) {
        UUID playerId = player.getUniqueId();

        if (!playerBossBars.containsKey(playerId)) {
            showZoneProgress(player, zoneName, currentStage, totalStages);
            return;
        }

        BossBar bossBar = playerBossBars.get(playerId);
        double progress = (double) currentStage / totalStages;
        String title = MessageUtil.colorize("&e" + zoneName + " &7- Stage " + currentStage + "/" + totalStages);

        bossBar.setTitle(title);
        bossBar.setProgress(Math.max(0, Math.min(1.0, progress)));
    }

    /**
     * Hide zone progress boss bar
     */
    public void hideZoneProgress(Player player) {
        UUID playerId = player.getUniqueId();

        if (playerBossBars.containsKey(playerId)) {
            playerBossBars.get(playerId).removePlayer(player);
            playerBossBars.remove(playerId);
        }
    }

    /**
     * Start boss bar update task
     */
    private void startUpdateTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            // Update mob health bars
            for (UUID playerId : mobBossBars.keySet()) {
                Player player = Bukkit.getPlayer(playerId);
                if (player == null || !player.isOnline()) {
                    hideMobHealth(player);
                }
            }
        }, 20L, 20L); // Every second

        Logger.debug("BossBar update task started");
    }

    /**
     * Get boss bar color based on health percentage
     */
    private BarColor getHealthColor(double healthPercentage) {
        if (healthPercentage > 75) {
            return BarColor.GREEN;
        } else if (healthPercentage > 50) {
            return BarColor.YELLOW;
        } else if (healthPercentage > 25) {
            return BarColor.RED;
        } else {
            return BarColor.PINK;
        }
    }

    /**
     * Shutdown manager
     */
    public void shutdown() {
        // Remove all boss bars
        for (BossBar bossBar : mobBossBars.values()) {
            bossBar.removeAll();
        }
        for (BossBar bossBar : playerBossBars.values()) {
            bossBar.removeAll();
        }

        mobBossBars.clear();
        playerBossBars.clear();

        Logger.debug("BossBarManager shutdown");
    }
}
