package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Manager for Title and Subtitle notifications
 * Provides visual feedback for important game events
 */
public class TitleManager {

    private final CelestialDungeons plugin;
    private final boolean enabled;
    private final int defaultFadeIn;
    private final int defaultStay;
    private final int defaultFadeOut;

    public TitleManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.enabled = plugin.getConfig().getBoolean("titles.enabled", true);
        this.defaultFadeIn = plugin.getConfig().getInt("titles.default-fade-in", 10);
        this.defaultStay = plugin.getConfig().getInt("titles.default-stay", 70);
        this.defaultFadeOut = plugin.getConfig().getInt("titles.default-fade-out", 20);
    }

    /**
     * Send title with subtitle to player
     */
    public void sendTitle(Player player, String title, String subtitle) {
        sendTitle(player, title, subtitle, defaultFadeIn, defaultStay, defaultFadeOut);
    }

    /**
     * Send title with subtitle and custom timings
     */
    public void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        if (!enabled) return;

        String coloredTitle = title != null ? MessageUtil.colorize(title) : "";
        String coloredSubtitle = subtitle != null ? MessageUtil.colorize(subtitle) : "";

        player.sendTitle(coloredTitle, coloredSubtitle, fadeIn, stay, fadeOut);
    }

    /**
     * Send title only (no subtitle)
     */
    public void sendTitleOnly(Player player, String title) {
        sendTitle(player, title, null);
    }

    /**
     * Send subtitle only (no title)
     */
    public void sendSubtitleOnly(Player player, String subtitle) {
        sendTitle(player, "", subtitle);
    }

    // ===== Event-specific title methods =====

    /**
     * Show zone join title
     */
    public void showZoneJoin(Player player, String zoneName) {
        if (!plugin.getConfig().getBoolean("titles.events.zone-join", true)) return;
        sendTitle(player, "&6&lEntering Zone", "&e" + zoneName, 10, 40, 10);
    }

    /**
     * Show zone leave title
     */
    public void showZoneLeave(Player player) {
        if (!plugin.getConfig().getBoolean("titles.events.zone-leave", true)) return;
        sendTitle(player, "&c&lLeaving Zone", "&7You have left the zone", 5, 30, 10);
    }

    /**
     * Show stage complete title
     */
    public void showStageComplete(Player player, int stage) {
        if (!plugin.getConfig().getBoolean("titles.events.stage-complete", true)) return;
        sendTitle(player, "&a&lSTAGE " + stage + " COMPLETE", "&6Next stage starting...", 10, 50, 10);
    }

    /**
     * Show zone complete title
     */
    public void showZoneComplete(Player player, String zoneName) {
        if (!plugin.getConfig().getBoolean("titles.events.zone-complete", true)) return;
        sendTitle(player, "&6&l✦ ZONE COMPLETE ✦", "&e" + zoneName, 15, 60, 15);
    }

    /**
     * Show level up title
     */
    public void showLevelUp(Player player, int newLevel) {
        if (!plugin.getConfig().getBoolean("titles.events.level-up", true)) return;
        sendTitle(player, "&e&lLEVEL UP!", "&6Level " + newLevel, 10, 50, 10);
    }

    /**
     * Show sword level up title
     */
    public void showSwordLevelUp(Player player, int newLevel) {
        if (!plugin.getConfig().getBoolean("titles.events.sword-level-up", true)) return;
        sendTitle(player, "&6&l⚔ SWORD LEVEL UP!", "&eSword Level " + newLevel, 10, 50, 10);
    }

    /**
     * Show rebirth title
     */
    public void showRebirth(Player player, int rebirthCount) {
        if (!plugin.getConfig().getBoolean("titles.events.rebirth", true)) return;
        sendTitle(player, "&d&l✦ REBIRTH ✦", "&5Rebirth " + rebirthCount, 15, 70, 15);
    }

    /**
     * Show boss spawn title
     */
    public void showBossSpawn(Player player, String bossName) {
        if (!plugin.getConfig().getBoolean("titles.events.boss-spawn", true)) return;
        sendTitle(player, "&c&l⚠ BOSS SPAWNED ⚠", "&6" + bossName, 10, 60, 10);
    }

    /**
     * Show boss defeated title
     */
    public void showBossDefeated(Player player, String bossName) {
        if (!plugin.getConfig().getBoolean("titles.events.boss-defeated", true)) return;
        sendTitle(player, "&a&l✔ BOSS DEFEATED", "&e" + bossName, 10, 50, 10);
    }

    /**
     * Show critical hit title
     */
    public void showCriticalHit(Player player, double damage) {
        if (!plugin.getConfig().getBoolean("titles.events.critical-hit", false)) return; // Disabled by default
        sendTitle(player, "&c&lCRITICAL HIT!", "&6" + String.format("%.0f", damage) + " damage", 5, 20, 5);
    }

    /**
     * Show enchant proc title
     */
    public void showEnchantProc(Player player, String enchantName) {
        if (!plugin.getConfig().getBoolean("titles.events.enchant-proc", false)) return; // Disabled by default
        sendSubtitleOnly(player, "&5✦ " + enchantName + " activated!");
    }

    /**
     * Show death title
     */
    public void showDeath(Player player) {
        if (!plugin.getConfig().getBoolean("titles.events.death", true)) return;
        sendTitle(player, "&c&l☠ YOU DIED ☠", "&7Respawning...", 10, 50, 10);
    }

    /**
     * Show reward title
     */
    public void showReward(Player player, String rewardType, String amount) {
        if (!plugin.getConfig().getBoolean("titles.events.reward", true)) return;
        sendTitle(player, "&6&l+ " + amount, "&e" + rewardType, 5, 40, 10);
    }

    /**
     * Show currency gain title (for large amounts)
     */
    public void showCurrencyGain(Player player, String currencyName, double amount) {
        if (!plugin.getConfig().getBoolean("titles.events.currency-gain", false)) return; // Disabled by default
        sendTitle(player, "&6&l+ $" + String.format("%.0f", amount), "&e" + currencyName, 5, 30, 5);
    }

    /**
     * Show booster activated title
     */
    public void showBoosterActivated(Player player, String boosterType, double multiplier) {
        if (!plugin.getConfig().getBoolean("titles.events.booster-activated", true)) return;
        sendTitle(player, "&d&lBOOSTER ACTIVATED",
            "&e" + boosterType + " &6" + multiplier + "x", 10, 50, 10);
    }

    /**
     * Show booster expired title
     */
    public void showBoosterExpired(Player player, String boosterType) {
        if (!plugin.getConfig().getBoolean("titles.events.booster-expired", true)) return;
        sendSubtitleOnly(player, "&c" + boosterType + " booster expired");
    }

    /**
     * Show custom title from config
     */
    public void showCustomTitle(Player player, String configPath) {
        String title = plugin.getConfig().getString("titles.custom." + configPath + ".title", "");
        String subtitle = plugin.getConfig().getString("titles.custom." + configPath + ".subtitle", "");
        int fadeIn = plugin.getConfig().getInt("titles.custom." + configPath + ".fade-in", defaultFadeIn);
        int stay = plugin.getConfig().getInt("titles.custom." + configPath + ".stay", defaultStay);
        int fadeOut = plugin.getConfig().getInt("titles.custom." + configPath + ".fade-out", defaultFadeOut);

        sendTitle(player, title, subtitle, fadeIn, stay, fadeOut);
    }

    /**
     * Broadcast title to all players in a zone
     */
    public void broadcastToZone(String zoneId, String title, String subtitle) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            es.celestial.celestialdungeons.storage.data.EdPlayer edPlayer =
                plugin.getStorageManager().getPlayer(player.getUniqueId());

            if (edPlayer != null && edPlayer.isInZone() && edPlayer.getCurrentZoneId().equals(zoneId)) {
                sendTitle(player, title, subtitle);
            }
        }
    }

    /**
     * Clear title for player
     */
    public void clearTitle(Player player) {
        player.resetTitle();
    }

    // Getters
    public boolean isEnabled() {
        return enabled;
    }
}
