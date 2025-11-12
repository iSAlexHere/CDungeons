package es.celestial.celestialdungeons.config;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Configuration manager for CelestialDungeons
 * Handles loading and saving of config files
 */
public class ConfigManager {

    private final CelestialDungeons plugin;
    private final Map<String, FileConfiguration> configs;
    private final Map<String, File> configFiles;

    // Main config files
    private FileConfiguration mainConfig;
    private FileConfiguration messagesConfig;
    private FileConfiguration zonesConfig;
    private FileConfiguration mobsConfig;
    private FileConfiguration swordsConfig;
    private FileConfiguration enchantsConfig;

    public ConfigManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.configs = new HashMap<>();
        this.configFiles = new HashMap<>();
    }

    /**
     * Load all configuration files
     */
    public void loadConfigs() {
        // Create plugin data folder
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        // Load main configs
        mainConfig = loadConfig("config.yml");
        messagesConfig = loadConfig("messages.yml");

        // Load data configs - now with default content from resources
        zonesConfig = loadConfig("zones.yml");
        mobsConfig = loadConfig("mobs.yml");
        swordsConfig = loadConfig("swords.yml");
        enchantsConfig = loadConfig("enchants.yml");

        Logger.debug("All configuration files loaded");
    }

    /**
     * Load a configuration file
     *
     * @param fileName File name
     * @return FileConfiguration
     */
    private FileConfiguration loadConfig(String fileName) {
        return loadConfig(fileName, false);
    }

    /**
     * Load a configuration file
     *
     * @param fileName File name
     * @param createEmpty Create empty file if doesn't exist
     * @return FileConfiguration
     */
    private FileConfiguration loadConfig(String fileName, boolean createEmpty) {
        File file = new File(plugin.getDataFolder(), fileName);

        // Create from resource if doesn't exist
        if (!file.exists()) {
            if (createEmpty) {
                try {
                    file.createNewFile();
                    Logger.debug("Created empty config file: " + fileName);
                } catch (IOException e) {
                    Logger.error("Failed to create config file: " + fileName);
                    e.printStackTrace();
                }
            } else {
                plugin.saveResource(fileName, false);
                Logger.debug("Created config file from resource: " + fileName);
            }
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        configs.put(fileName, config);
        configFiles.put(fileName, file);

        return config;
    }

    /**
     * Save a configuration file
     *
     * @param fileName File name
     */
    public void saveConfig(String fileName) {
        FileConfiguration config = configs.get(fileName);
        File file = configFiles.get(fileName);

        if (config != null && file != null) {
            try {
                config.save(file);
                Logger.debug("Saved config file: " + fileName);
            } catch (IOException e) {
                Logger.error("Failed to save config file: " + fileName);
                e.printStackTrace();
            }
        }
    }

    /**
     * Reload a configuration file
     *
     * @param fileName File name
     */
    public void reloadConfig(String fileName) {
        File file = configFiles.get(fileName);
        if (file != null && file.exists()) {
            FileConfiguration config = YamlConfiguration.loadConfiguration(file);
            configs.put(fileName, config);
            Logger.debug("Reloaded config file: " + fileName);
        }
    }

    /**
     * Get a configuration file
     *
     * @param fileName File name
     * @return FileConfiguration
     */
    public FileConfiguration getConfig(String fileName) {
        return configs.get(fileName);
    }

    /**
     * Save main config
     */
    public void saveMainConfig() {
        saveConfig("config.yml");
    }

    /**
     * Reload all configs
     */
    public void reloadAll() {
        configs.keySet().forEach(this::reloadConfig);

        // Update references
        mainConfig = configs.get("config.yml");
        messagesConfig = configs.get("messages.yml");
        zonesConfig = configs.get("zones.yml");
        mobsConfig = configs.get("mobs.yml");
        swordsConfig = configs.get("swords.yml");
        enchantsConfig = configs.get("enchants.yml");

        Logger.debug("All configs reloaded");
    }

    // Getters for specific configs

    public FileConfiguration getMainConfig() {
        return mainConfig;
    }

    public FileConfiguration getMessagesConfig() {
        return messagesConfig;
    }

    public FileConfiguration getZonesConfig() {
        return zonesConfig;
    }

    public FileConfiguration getMobsConfig() {
        return mobsConfig;
    }

    public FileConfiguration getSwordsConfig() {
        return swordsConfig;
    }

    public FileConfiguration getEnchantsConfig() {
        return enchantsConfig;
    }

    // Save specific configs

    public void saveZonesConfig() {
        saveConfig("zones.yml");
    }

    public void saveMobsConfig() {
        saveConfig("mobs.yml");
    }

    public void saveSwordsConfig() {
        saveConfig("swords.yml");
    }

    public void saveEnchantsConfig() {
        saveConfig("enchants.yml");
    }
}
