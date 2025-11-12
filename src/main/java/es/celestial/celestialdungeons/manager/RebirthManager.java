package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.enums.CurrencyType;
import es.celestial.celestialdungeons.storage.data.EdPlayer;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Manager for Rebirth System
 * Core gameplay loop mechanic - Based on EnchantedMC Dungeons wiki
 */
public class RebirthManager {

    private final CelestialDungeons plugin;
    private final boolean enabled;
    private final int startingRebirths;
    private final int maxRebirths;
    private final double moneyReqBase;
    private final double moneyReqExponent;
    private final double moneyMultiplierPerRebirth;

    // Reset flags
    private final boolean resetMoney;
    private final boolean resetSwordSkin;
    private final boolean resetStage;
    private final boolean resetSwordLevel;
    private final boolean resetEnchants;

    // Upgrade configs: type -> (baseMultiplier, maxLevel, costPerLevel)
    private final Map<String, UpgradeConfig> upgradeConfigs;

    public RebirthManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        FileConfiguration config = plugin.getConfig();

        this.enabled = config.getBoolean("rebirth.enabled", true);
        this.startingRebirths = config.getInt("rebirth.starting-rebirths", 0);
        this.maxRebirths = config.getInt("rebirth.max-rebirths", 0); // 0 = unlimited

        // Money requirement
        this.moneyReqBase = config.getDouble("rebirth.money-requirement.base", 10000.0);
        this.moneyReqExponent = config.getDouble("rebirth.money-requirement.exponent", 1.5);
        this.moneyMultiplierPerRebirth = config.getDouble("rebirth.money-multiplier-per-rebirth", 0.25);

        // Reset flags
        ConfigurationSection resetSection = config.getConfigurationSection("rebirth.reset");
        if (resetSection != null) {
            this.resetMoney = resetSection.getBoolean("money", true);
            this.resetSwordSkin = resetSection.getBoolean("sword-skin", true);
            this.resetStage = resetSection.getBoolean("stage", true);
            this.resetSwordLevel = resetSection.getBoolean("sword-level", false);
            this.resetEnchants = resetSection.getBoolean("enchants", false);
        } else {
            this.resetMoney = true;
            this.resetSwordSkin = true;
            this.resetStage = true;
            this.resetSwordLevel = false;
            this.resetEnchants = false;
        }

        // Load upgrade configs
        this.upgradeConfigs = new HashMap<>();
        ConfigurationSection upgradesSection = config.getConfigurationSection("rebirth.upgrades");
        if (upgradesSection != null) {
            for (String key : upgradesSection.getKeys(false)) {
                ConfigurationSection upgradeSection = upgradesSection.getConfigurationSection(key);
                if (upgradeSection != null) {
                    UpgradeConfig cfg = new UpgradeConfig(
                        key,
                        upgradeSection.getDouble("base-multiplier", 0.1),
                        upgradeSection.getInt("max-level", 100),
                        upgradeSection.getInt("cost-per-level", 1)
                    );
                    upgradeConfigs.put(key, cfg);
                }
            }
        }
    }

    /**
     * Check if player can rebirth
     */
    public boolean canRebirth(Player player, EdPlayer edPlayer) {
        if (!enabled) return false;
        if (maxRebirths > 0 && edPlayer.getRebirths() >= maxRebirths) return false;

        double moneyRequired = getMoneyRequired(edPlayer.getRebirths());
        double currentMoney = edPlayer.getCurrency(CurrencyType.MONEY.getId());

        return currentMoney >= moneyRequired;
    }

    /**
     * Perform rebirth
     */
    public boolean rebirth(Player player, EdPlayer edPlayer) {
        if (!canRebirth(player, edPlayer)) {
            MessageUtil.sendRaw(player, "&cYou cannot rebirth yet!");
            return false;
        }

        // Apply resets
        if (resetMoney) {
            edPlayer.setCurrency(CurrencyType.MONEY.getId(), 0.0);
        }

        if (resetStage) {
            edPlayer.setCurrentStage(0);
            // Teleport to first stage if in zone
            if (edPlayer.isInZone()) {
                // This will be handled by ZoneManager
            }
        }

        if (resetSwordSkin) {
            // Reset sword skin (will be implemented with SwordSkinManager)
        }

        if (resetSwordLevel) {
            edPlayer.setSwordLevel(1);
            edPlayer.setSwordExp(0);
        }

        if (resetEnchants) {
            edPlayer.getEnchantments().clear();
        }

        // Add rebirth
        edPlayer.addRebirth();
        edPlayer.addRebirthPoints(1); // 1 point per rebirth

        // Send messages
        MessageUtil.sendRaw(player, "");
        MessageUtil.sendRaw(player, "&6&l⟪ REBIRTH ⟫");
        MessageUtil.sendRaw(player, "");
        MessageUtil.sendRaw(player, "&eYou have rebirthed!");
        MessageUtil.sendRaw(player, "&aTotal Rebirths: &f" + edPlayer.getRebirths());
        MessageUtil.sendRaw(player, "&aRebirth Points: &f" + edPlayer.getRebirthPoints());
        MessageUtil.sendRaw(player, "&aMoney Multiplier: &f" + getMoneyMultiplier(edPlayer) + "x");
        MessageUtil.sendRaw(player, "");

        // Show title notification
        plugin.getTitleManager().showRebirth(player, edPlayer.getRebirths());

        // Play effects
        player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        player.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
            new net.md_5.bungee.api.chat.TextComponent("§6§l✦ REBIRTH ✦"));

        return true;
    }

    /**
     * Purchase rebirth upgrade
     */
    public boolean purchaseUpgrade(Player player, EdPlayer edPlayer, String upgradeType) {
        UpgradeConfig config = upgradeConfigs.get(upgradeType);
        if (config == null) {
            MessageUtil.sendRaw(player, "&cInvalid upgrade type!");
            return false;
        }

        int currentLevel = edPlayer.getRebirthUpgrade(upgradeType);
        if (currentLevel >= config.maxLevel) {
            MessageUtil.sendRaw(player, "&cThis upgrade is already at max level!");
            return false;
        }

        int cost = config.costPerLevel;
        if (!edPlayer.removeRebirthPoints(cost)) {
            MessageUtil.sendRaw(player, "&cYou don't have enough rebirth points! Need: " + cost);
            return false;
        }

        // Apply upgrade
        edPlayer.addRebirthUpgrade(upgradeType, 1);

        // Send message
        String upgradeName = upgradeType.substring(0, 1).toUpperCase() + upgradeType.substring(1);
        MessageUtil.sendRaw(player, "&aUpgraded &e" + upgradeName + " &ato level &f" +
            edPlayer.getRebirthUpgrade(upgradeType) + "&a!");
        MessageUtil.sendRaw(player, "&aMultiplier: &f" + getUpgradeMultiplier(edPlayer, upgradeType) + "x");

        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.5f);

        return true;
    }

    /**
     * Perform rebirth (wrapper method)
     */
    public boolean performRebirth(Player player) {
        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return false;
        return rebirth(player, edPlayer);
    }

    /**
     * Get upgrade cost
     */
    public int getUpgradeCost(String upgradeType, int currentLevel) {
        UpgradeConfig config = upgradeConfigs.get(upgradeType);
        if (config == null) return 0;
        return config.costPerLevel;
    }

    /**
     * Get money required for next rebirth
     */
    public double getMoneyRequired(int currentRebirths) {
        return moneyReqBase * Math.pow(currentRebirths, moneyReqExponent);
    }

    /**
     * Get money multiplier from rebirths
     */
    public double getMoneyMultiplier(EdPlayer edPlayer) {
        return 1.0 + (edPlayer.getRebirths() * moneyMultiplierPerRebirth);
    }

    /**
     * Get multiplier for specific upgrade
     */
    public double getUpgradeMultiplier(EdPlayer edPlayer, String upgradeType) {
        UpgradeConfig config = upgradeConfigs.get(upgradeType);
        if (config == null) return 1.0;

        int level = edPlayer.getRebirthUpgrade(upgradeType);
        return 1.0 + (level * config.baseMultiplier);
    }

    /**
     * Get souls multiplier (from rebirth upgrades)
     */
    public double getSoulsMultiplier(EdPlayer edPlayer) {
        return getUpgradeMultiplier(edPlayer, "souls");
    }

    /**
     * Get essence multiplier (from rebirth upgrades)
     */
    public double getEssenceMultiplier(EdPlayer edPlayer) {
        return getUpgradeMultiplier(edPlayer, "essence");
    }

    /**
     * Get enchant proc multiplier (from rebirth upgrades)
     */
    public double getEnchantMultiplier(EdPlayer edPlayer) {
        return getUpgradeMultiplier(edPlayer, "enchant");
    }

    /**
     * Get damage multiplier (from rebirth upgrades)
     */
    public double getDamageMultiplier(EdPlayer edPlayer) {
        return getUpgradeMultiplier(edPlayer, "damage");
    }

    // Getters
    public boolean isEnabled() {
        return enabled;
    }

    public Map<String, UpgradeConfig> getUpgradeConfigs() {
        return upgradeConfigs;
    }

    /**
     * Upgrade configuration class
     */
    public static class UpgradeConfig {
        public final String type;
        public final double baseMultiplier;
        public final int maxLevel;
        public final int costPerLevel;

        public UpgradeConfig(String type, double baseMultiplier, int maxLevel, int costPerLevel) {
            this.type = type;
            this.baseMultiplier = baseMultiplier;
            this.maxLevel = maxLevel;
            this.costPerLevel = costPerLevel;
        }
    }
}
