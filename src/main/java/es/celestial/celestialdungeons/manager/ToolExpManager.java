package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.storage.data.EdPlayer;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

/**
 * Manager for Sword Leveling (Tool EXP) System
 * Based on EnchantedMC Dungeons wiki
 */
public class ToolExpManager {

    private final CelestialDungeons plugin;
    private final boolean enabled;
    private final int startingLevel;
    private final int maxLevel;
    private final double expPerSwing;
    private final double expPerKill;
    private final double baseExpPerLevel;
    private final double expMultiplier;
    private final boolean showLevelup;
    private final boolean showExpInLore;

    public ToolExpManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        FileConfiguration config = plugin.getConfig();

        this.enabled = config.getBoolean("sword-leveling.enabled", true);
        this.startingLevel = config.getInt("sword-leveling.starting-level", 1);
        this.maxLevel = config.getInt("sword-leveling.max-level", 100);
        this.expPerSwing = config.getDouble("sword-leveling.exp-per-swing", 1.0);
        this.expPerKill = config.getDouble("sword-leveling.exp-per-kill", 5.0);
        this.baseExpPerLevel = config.getDouble("sword-leveling.base-exp-per-level", 100.0);
        this.expMultiplier = config.getDouble("sword-leveling.exp-multiplier", 1.5);
        this.showLevelup = config.getBoolean("sword-leveling.show-levelup", true);
        this.showExpInLore = config.getBoolean("sword-leveling.show-exp-in-lore", true);
    }

    /**
     * Add exp on swing
     */
    public void onSwing(Player player) {
        if (!enabled) return;

        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return;

        // Track swing
        edPlayer.addSwing();

        // Add exp
        double exp = expPerSwing;

        // Apply sword booster if active
        if (edPlayer.hasBooster("sword_exp")) {
            exp *= edPlayer.getBooster("sword_exp").getMultiplier();
        }

        addExp(player, edPlayer, exp);
    }

    /**
     * Add exp on kill
     */
    public void onKill(Player player) {
        if (!enabled) return;

        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return;

        double exp = expPerKill;

        // Apply sword booster if active
        if (edPlayer.hasBooster("sword_exp")) {
            exp *= edPlayer.getBooster("sword_exp").getMultiplier();
        }

        addExp(player, edPlayer, exp);
    }

    /**
     * Add tool exp to player
     */
    public void addExp(Player player, EdPlayer edPlayer, double amount) {
        if (edPlayer.getSwordLevel() >= maxLevel) {
            return; // Already max level
        }

        edPlayer.addSwordExp(amount);

        // Check for level up
        while (edPlayer.getSwordExp() >= getRequiredExp(edPlayer.getSwordLevel())) {
            levelUp(player, edPlayer);
        }
    }

    /**
     * Level up sword
     */
    private void levelUp(Player player, EdPlayer edPlayer) {
        if (edPlayer.getSwordLevel() >= maxLevel) {
            return;
        }

        // Remove exp for this level
        edPlayer.setSwordExp(edPlayer.getSwordExp() - getRequiredExp(edPlayer.getSwordLevel()));

        // Increase level
        edPlayer.setSwordLevel(edPlayer.getSwordLevel() + 1);

        // Show level up message
        if (showLevelup) {
            String message = plugin.getConfig().getString("messages.sword-leveling.level-up",
                "&6&lSWORD LEVEL UP! &eYour sword is now level {level}!");
            message = message.replace("{level}", String.valueOf(edPlayer.getSwordLevel()));
            MessageUtil.sendRaw(player, message);

            // Show title notification
            plugin.getTitleManager().showSwordLevelUp(player, edPlayer.getSwordLevel());

            // Play sound
            player.playSound(player.getLocation(),
                org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 2.0f);
        }

        // Check if unlocked new enchants
        checkEnchantUnlocks(player, edPlayer.getSwordLevel());

        // Update sword lore with new level/exp
        plugin.getSwordManager().updateMainSwordLore(player);
    }

    /**
     * Check if new enchants were unlocked at this level
     */
    private void checkEnchantUnlocks(Player player, int level) {
        // This will be integrated with EnchantManager later
        // For now, just notify if certain milestone levels
        if (level == 10 || level == 25 || level == 50 || level == 75 || level == 100) {
            String message = "&d&l✦ &5New enchants unlocked at level " + level + "!";
            MessageUtil.sendRaw(player, message);
        }
    }

    /**
     * Calculate required exp for next level
     * Formula: level^2 * base-exp * multiplier
     */
    public double getRequiredExp(int level) {
        return Math.pow(level, 2) * baseExpPerLevel * expMultiplier;
    }

    /**
     * Get progress percentage to next level
     */
    public double getProgressPercentage(EdPlayer edPlayer) {
        if (edPlayer.getSwordLevel() >= maxLevel) {
            return 100.0;
        }

        double required = getRequiredExp(edPlayer.getSwordLevel());
        return (edPlayer.getSwordExp() / required) * 100.0;
    }

    /**
     * Get formatted progress bar
     */
    public String getProgressBar(EdPlayer edPlayer, int length) {
        if (edPlayer.getSwordLevel() >= maxLevel) {
            return "&6" + "█".repeat(length) + " &e100%";
        }

        double percentage = getProgressPercentage(edPlayer);
        int filled = (int) ((percentage / 100.0) * length);
        int empty = length - filled;

        return "&6" + "█".repeat(filled) + "&7" + "█".repeat(empty) +
               " &e" + String.format("%.1f", percentage) + "%";
    }

    // Getters
    public boolean isEnabled() {
        return enabled;
    }

    public int getMaxLevel() {
        return maxLevel;
    }

    public boolean isShowExpInLore() {
        return showExpInLore;
    }
}
