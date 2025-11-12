package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.model.CustomEnchant;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Manager for custom enchantments
 */
public class EnchantManager {

    private final CelestialDungeons plugin;
    private final Map<String, CustomEnchant> enchants;
    private final Map<UUID, Map<String, Integer>> playerEnchants;

    public EnchantManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.enchants = new HashMap<>();
        this.playerEnchants = new HashMap<>();
    }

    /**
     * Load enchantments
     */
    public void load() {
        enchants.clear();

        FileConfiguration config = plugin.getConfigManager().getEnchantsConfig();
        ConfigurationSection enchantsSection = config.getConfigurationSection("enchants");

        if (enchantsSection != null) {
            for (String key : enchantsSection.getKeys(false)) {
                CustomEnchant enchant = loadEnchant(key, enchantsSection.getConfigurationSection(key));
                if (enchant != null) {
                    enchants.put(key, enchant);
                    Logger.debug("Loaded enchant: " + key);
                }
            }
        }

        Logger.debug("EnchantManager loaded (" + enchants.size() + " enchants)");
    }

    /**
     * Load a single enchantment
     */
    private CustomEnchant loadEnchant(String id, ConfigurationSection section) {
        if (section == null) {
            return null;
        }

        CustomEnchant enchant = new CustomEnchant(id);
        enchant.setDisplayName(section.getString("display-name", id));
        enchant.setDescription(section.getString("description", ""));
        enchant.setMaxLevel(section.getInt("max-level", 10));
        enchant.setBaseChance(section.getDouble("base-chance", 0.1));
        enchant.setChancePerLevel(section.getDouble("chance-per-level", 0.05));

        String typeStr = section.getString("type", "COMBAT");
        try {
            enchant.setType(CustomEnchant.EnchantType.valueOf(typeStr.toUpperCase()));
        } catch (IllegalArgumentException e) {
            enchant.setType(CustomEnchant.EnchantType.COMBAT);
        }

        return enchant;
    }

    /**
     * Reload enchantments
     */
    public void reload() {
        load();
        Logger.debug("EnchantManager reloaded");
    }

    /**
     * Register a custom enchantment
     */
    public void registerEnchant(CustomEnchant enchant) {
        enchants.put(enchant.getId(), enchant);
        Logger.debug("Registered enchant: " + enchant.getId());
    }

    /**
     * Get enchantment by ID
     */
    public CustomEnchant getEnchant(String id) {
        return enchants.get(id);
    }

    /**
     * Get all enchantments
     */
    public Collection<CustomEnchant> getAllEnchants() {
        return enchants.values();
    }

    /**
     * Get player enchantment level
     */
    public int getEnchantLevel(UUID playerId, String enchantId) {
        if (!playerEnchants.containsKey(playerId)) {
            playerEnchants.put(playerId, new HashMap<>());
        }
        return playerEnchants.get(playerId).getOrDefault(enchantId, 0);
    }

    /**
     * Set player enchantment level
     */
    public void setEnchantLevel(UUID playerId, String enchantId, int level) {
        if (!playerEnchants.containsKey(playerId)) {
            playerEnchants.put(playerId, new HashMap<>());
        }

        CustomEnchant enchant = getEnchant(enchantId);
        if (enchant != null) {
            int finalLevel = Math.min(level, enchant.getMaxLevel());
            playerEnchants.get(playerId).put(enchantId, finalLevel);
        }
    }

    /**
     * Add enchantment level
     */
    public void addEnchantLevel(UUID playerId, String enchantId, int levels) {
        int currentLevel = getEnchantLevel(playerId, enchantId);
        setEnchantLevel(playerId, enchantId, currentLevel + levels);
    }

    /**
     * Check if enchantment activates (random chance based on level)
     */
    public boolean checkActivation(UUID playerId, String enchantId) {
        CustomEnchant enchant = getEnchant(enchantId);
        if (enchant == null) {
            return false;
        }

        int level = getEnchantLevel(playerId, enchantId);
        if (level <= 0) {
            return false;
        }

        double chance = enchant.calculateChance(level);
        return Math.random() < chance;
    }

    /**
     * Get all player enchantments
     */
    public Map<String, Integer> getPlayerEnchants(UUID playerId) {
        if (!playerEnchants.containsKey(playerId)) {
            playerEnchants.put(playerId, new HashMap<>());
        }
        return playerEnchants.get(playerId);
    }

    /**
     * Clear player cache
     */
    public void clearCache(UUID playerId) {
        playerEnchants.remove(playerId);
    }
}
