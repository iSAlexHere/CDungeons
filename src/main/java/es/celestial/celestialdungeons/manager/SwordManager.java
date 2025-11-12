package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.model.CustomSword;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Manager for custom swords
 */
public class SwordManager {

    private final CelestialDungeons plugin;
    private final Map<String, CustomSword> swords;

    public SwordManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.swords = new HashMap<>();
    }

    /**
     * Load swords
     */
    public void load() {
        swords.clear();

        FileConfiguration config = plugin.getConfigManager().getSwordsConfig();
        ConfigurationSection swordsSection = config.getConfigurationSection("swords");

        if (swordsSection != null) {
            for (String key : swordsSection.getKeys(false)) {
                CustomSword sword = loadSword(key, swordsSection.getConfigurationSection(key));
                if (sword != null) {
                    swords.put(key, sword);
                    Logger.debug("Loaded sword: " + key);
                }
            }
        }

        Logger.debug("SwordManager loaded (" + swords.size() + " swords)");
    }

    /**
     * Load a single sword
     */
    private CustomSword loadSword(String id, ConfigurationSection section) {
        if (section == null) {
            return null;
        }

        CustomSword sword = new CustomSword(id);
        sword.setDisplayName(section.getString("display-name", id));
        sword.setBaseDamage(section.getDouble("base-damage", 10.0));
        sword.setCustomModelData(section.getInt("custom-model-data", 0));

        // Material
        String materialStr = section.getString("material", "DIAMOND_SWORD");
        try {
            sword.setMaterial(Material.valueOf(materialStr.toUpperCase()));
        } catch (IllegalArgumentException e) {
            sword.setMaterial(Material.DIAMOND_SWORD);
        }

        // Lore
        if (section.contains("lore")) {
            sword.setLore(section.getStringList("lore"));
        }

        // Enchantments
        if (section.contains("enchantments")) {
            sword.setEnchantments(section.getStringList("enchantments"));
        }

        return sword;
    }

    /**
     * Reload swords
     */
    public void reload() {
        load();
        Logger.debug("SwordManager reloaded");
    }

    /**
     * Register a custom sword
     */
    public void registerSword(CustomSword sword) {
        swords.put(sword.getId(), sword);
        Logger.debug("Registered sword: " + sword.getId());
    }

    /**
     * Get sword by ID
     */
    public CustomSword getSword(String id) {
        return swords.get(id);
    }

    /**
     * Get all swords
     */
    public Collection<CustomSword> getAllSwords() {
        return swords.values();
    }

    /**
     * Give sword to player
     */
    public void giveSword(Player player, String swordId) {
        CustomSword sword = getSword(swordId);
        if (sword != null) {
            ItemStack item = sword.toItemStack();
            player.getInventory().addItem(item);
        }
    }

    /**
     * Get sword from ItemStack
     */
    public CustomSword getSwordFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }

        for (CustomSword sword : swords.values()) {
            ItemStack swordItem = sword.toItemStack();
            if (swordItem.isSimilar(item)) {
                return sword;
            }
        }

        return null;
    }

    /**
     * Check if item is a custom sword
     */
    public boolean isCustomSword(ItemStack item) {
        return getSwordFromItem(item) != null;
    }

    /**
     * Get sword damage (base damage + player level bonuses)
     */
    public double getSwordDamage(Player player, CustomSword sword) {
        double baseDamage = sword.getBaseDamage();

        // Add level bonus
        if (plugin.getLevelingManager() != null) {
            int level = plugin.getLevelingManager().getLevel(player.getUniqueId());
            double multiplier = plugin.getConfigManager().getMainConfig()
                .getDouble("combat.damage-multiplier", 0.1);
            baseDamage *= (1 + (level * multiplier));
        }

        // Add booster multiplier
        if (plugin.getBoosterManager() != null) {
            baseDamage *= plugin.getBoosterManager().getDamageMultiplier(player.getUniqueId());
        }

        return baseDamage;
    }

    /**
     * Get player's current sword damage
     */
    public double getPlayerSwordDamage(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        CustomSword sword = getSwordFromItem(mainHand);

        if (sword != null) {
            return getSwordDamage(player, sword);
        }

        return 0.0;
    }
}
