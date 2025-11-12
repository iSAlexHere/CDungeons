package es.celestial.celestialdungeons;

import es.celestial.celestialdungeons.api.CelestialDungeonsAPI;
import es.celestial.celestialdungeons.command.*;
import es.celestial.celestialdungeons.commands.CommandManager;
import es.celestial.celestialdungeons.config.ConfigManager;
import es.celestial.celestialdungeons.currencies.CurrencyCommand;
import es.celestial.celestialdungeons.database.DatabaseManager;
import es.celestial.celestialdungeons.hooks.HookManager;
import es.celestial.celestialdungeons.leveling.LevelCommand;
import es.celestial.celestialdungeons.listener.*;
import es.celestial.celestialdungeons.manager.*;
import es.celestial.celestialdungeons.storage.StorageListener;
import es.celestial.celestialdungeons.storage.StorageManager;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * CelestialDungeons - Main plugin class
 * RPG Dungeon plugin with zones, custom combat, enchantments, and leveling
 *
 * @author Celestial
 * @version 2.0.0-CLEAN
 */
public class CelestialDungeons extends JavaPlugin {

    // Singleton instance
    private static CelestialDungeons instance;

    // Managers
    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private StorageManager storageManager;
    private CommandManager commandManager;
    private HookManager hookManager;
    private ZoneManager zoneManager;
    private MobManager mobManager;
    private SwordManager swordManager;
    private EnchantManager enchantManager;
    private CurrencyManager currencyManager;
    private LevelingManager levelingManager;
    private BoosterManager boosterManager;
    private GuiManager guiManager;
    private ActionManager actionManager;
    private SummaryManager summaryManager;
    private BossBarManager bossBarManager;
    private ActionbarManager actionbarManager;
    private XpBarManager xpBarManager;
    private CrystalManager crystalManager;
    private ModelManager modelManager;
    private TitleManager titleManager;

    // Phase 1: Core Gameplay Loop Managers
    private ToolExpManager toolExpManager;
    private RebirthManager rebirthManager;

    // Phase 3: Companions & Money System
    private CompanionManager companionManager;

    // API
    private CelestialDungeonsAPI api;

    // Debug mode
    private boolean debugMode = false;

    @Override
    public void onLoad() {
        // Set instance
        instance = this;

        Logger.info("===========================================");
        Logger.info("  CelestialDungeons v" + getDescription().getVersion());
        Logger.info("  Loading plugin...");
        Logger.info("===========================================");

        // Initialize config manager first
        this.configManager = new ConfigManager(this);
        this.configManager.loadConfigs();

        // Set debug mode from config
        this.debugMode = configManager.getMainConfig().getBoolean("general.debug", false);
        Logger.setDebugMode(debugMode);

        Logger.debug("Configuration loaded successfully");
    }

    @Override
    public void onEnable() {
        long startTime = System.currentTimeMillis();

        try {
            // Initialize database
            Logger.info("Initializing database...");
            this.databaseManager = new DatabaseManager(this);
            this.databaseManager.initialize();
            Logger.debug("Database initialized");

            // Initialize storage system
            Logger.info("Initializing storage system...");
            this.storageManager = new StorageManager(this);
            this.storageManager.initialize();
            Logger.debug("Storage system initialized");

            // Initialize hooks
            Logger.info("Loading plugin hooks...");
            this.hookManager = new HookManager(this);
            this.hookManager.initializeHooks();
            Logger.debug("Plugin hooks loaded");

            // Initialize managers
            Logger.info("Loading managers...");
            initializeManagers();
            Logger.debug("Managers loaded");

            // Register listeners
            Logger.info("Registering event listeners...");
            registerListeners();
            Logger.debug("Listeners registered");

            // Register commands
            Logger.info("Registering commands...");
            registerCommands();
            Logger.debug("Commands registered");

            // Initialize API
            Logger.info("Initializing API...");
            this.api = new CelestialDungeonsAPI(this);
            CelestialDungeonsAPI.setInstance(this.api);
            Logger.debug("API initialized");

            // Register PlaceholderAPI if available
            if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                Logger.info("PlaceholderAPI found, registering placeholders...");
                // TODO: Register placeholders
                Logger.debug("PlaceholderAPI integration enabled");
            }

            // Start auto-save task
            startAutoSaveTask();

            long loadTime = System.currentTimeMillis() - startTime;
            Logger.info("===========================================");
            Logger.info("  CelestialDungeons v" + getDescription().getVersion());
            Logger.info("  Successfully enabled in " + loadTime + "ms");
            Logger.info("===========================================");

        } catch (Exception e) {
            Logger.error("Failed to enable plugin!");
            e.printStackTrace();
            Bukkit.getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        Logger.info("===========================================");
        Logger.info("  CelestialDungeons v" + getDescription().getVersion());
        Logger.info("  Disabling plugin...");
        Logger.info("===========================================");

        try {
            // Save all data
            Logger.info("Saving all data...");
            if (storageManager != null) {
                storageManager.saveAllPlayers();
            }
            if (databaseManager != null) {
                databaseManager.saveAll();
            }

            // Unhook from external plugins
            if (hookManager != null) {
                Logger.info("Unhooking from external plugins...");
                hookManager.unhookAll();
            }

            // Clean up managers
            Logger.info("Cleaning up managers...");
            if (zoneManager != null) {
                zoneManager.shutdown();
            }
            if (mobManager != null) {
                mobManager.shutdown();
            }
            if (bossBarManager != null) {
                bossBarManager.shutdown();
            }
            if (modelManager != null) {
                modelManager.shutdown();
            }
            if (commandManager != null) {
                commandManager.unregisterAll();
            }

            // Close database
            if (databaseManager != null) {
                Logger.info("Closing database...");
                databaseManager.close();
            }

            Logger.info("===========================================");
            Logger.info("  CelestialDungeons disabled successfully");
            Logger.info("===========================================");

        } catch (Exception e) {
            Logger.error("Error during plugin shutdown!");
            e.printStackTrace();
        }
    }

    /**
     * Initialize all managers
     */
    private void initializeManagers() {
        // Core managers
        this.currencyManager = new CurrencyManager(this);
        this.levelingManager = new LevelingManager(this);
        this.enchantManager = new EnchantManager(this);
        this.swordManager = new SwordManager(this);
        this.boosterManager = new BoosterManager(this);
        this.crystalManager = new CrystalManager(this);

        // Phase 1: Core Gameplay Loop Managers
        this.toolExpManager = new ToolExpManager(this);
        this.rebirthManager = new RebirthManager(this);
        Logger.debug("Tool EXP and Rebirth managers initialized");

        // Phase 3: Companions & Money System
        this.companionManager = new CompanionManager(this);
        Logger.debug("Companion manager initialized");

        // Zone and mob managers
        this.zoneManager = new ZoneManager(this);
        this.mobManager = new MobManager(this);

        // UI managers
        this.guiManager = new GuiManager(this);
        this.bossBarManager = new BossBarManager(this);
        this.actionbarManager = new ActionbarManager(this);
        this.xpBarManager = new XpBarManager(this);
        this.titleManager = new TitleManager(this);

        // Utility managers
        this.actionManager = new ActionManager(this);
        this.summaryManager = new SummaryManager(this);
        this.modelManager = new ModelManager(this);

        // Load manager data
        currencyManager.load();
        levelingManager.load();
        enchantManager.load();
        boosterManager.load();
        zoneManager.load();
        mobManager.load();
        modelManager.load();

        Logger.debug("All managers initialized successfully");
    }

    /**
     * Register event listeners
     */
    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new CombatListener(this), this);
        getServer().getPluginManager().registerEvents(new ZoneListener(this), this);
        getServer().getPluginManager().registerEvents(new InventoryListener(this), this);
        getServer().getPluginManager().registerEvents(new StorageListener(this, storageManager), this);

        Logger.debug("Event listeners registered");
    }

    /**
     * Register commands
     */
    private void registerCommands() {
        // Initialize command manager
        this.commandManager = new CommandManager(this);

        // Register legacy commands
        getCommand("CelestialDungeons").setExecutor(new MainCommand(this));
        getCommand("zones").setExecutor(new ZoneCommand(this));
        getCommand("boosters").setExecutor(new BoosterCommand(this));
        getCommand("crystals").setExecutor(new CrystalCommand(this));
        getCommand("rebirth").setExecutor(new RebirthCommand(this));
        getCommand("companions").setExecutor(new CompanionCommand(this));

        // Register annotation-based commands
        commandManager.registerCommands(
            CurrencyCommand.class,
            LevelCommand.class
        );

        Logger.debug("Commands registered");
    }

    /**
     * Start auto-save task
     */
    private void startAutoSaveTask() {
        int interval = configManager.getMainConfig().getInt("database.save-interval", 60);

        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> {
            if (databaseManager != null) {
                Logger.debug("Auto-saving data...");
                databaseManager.saveAll();
            }
        }, interval * 20L, interval * 20L);

        Logger.debug("Auto-save task started (interval: " + interval + "s)");
    }

    /**
     * Reload plugin configuration and data
     */
    public void reload() {
        Logger.info("Reloading CelestialDungeons...");

        try {
            // Reload configs
            configManager.loadConfigs();
            MessageUtil.reload();

            // Reload managers
            zoneManager.reload();
            mobManager.reload();
            enchantManager.reload();
            currencyManager.reload();
            levelingManager.reload();
            boosterManager.reload();
            guiManager.reload();
            modelManager.reload();

            // Update debug mode
            this.debugMode = configManager.getMainConfig().getBoolean("general.debug", false);
            Logger.setDebugMode(debugMode);

            Logger.info("Reload complete!");

        } catch (Exception e) {
            Logger.error("Failed to reload plugin!");
            e.printStackTrace();
        }
    }

    // ===== Getters =====

    public static CelestialDungeons getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public ZoneManager getZoneManager() {
        return zoneManager;
    }

    public MobManager getMobManager() {
        return mobManager;
    }

    public SwordManager getSwordManager() {
        return swordManager;
    }

    public EnchantManager getEnchantManager() {
        return enchantManager;
    }

    public CurrencyManager getCurrencyManager() {
        return currencyManager;
    }

    public LevelingManager getLevelingManager() {
        return levelingManager;
    }

    public BoosterManager getBoosterManager() {
        return boosterManager;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    public ActionManager getActionManager() {
        return actionManager;
    }

    public SummaryManager getSummaryManager() {
        return summaryManager;
    }

    public BossBarManager getBossBarManager() {
        return bossBarManager;
    }

    public ActionbarManager getActionbarManager() {
        return actionbarManager;
    }

    public XpBarManager getXpBarManager() {
        return xpBarManager;
    }

    public CrystalManager getCrystalManager() {
        return crystalManager;
    }

    public ModelManager getModelManager() {
        return modelManager;
    }

    public StorageManager getStorageManager() {
        return storageManager;
    }

    public CommandManager getCommandManager() {
        return commandManager;
    }

    public HookManager getHookManager() {
        return hookManager;
    }

    public CelestialDungeonsAPI getAPI() {
        return api;
    }

    public ToolExpManager getToolExpManager() {
        return toolExpManager;
    }

    public RebirthManager getRebirthManager() {
        return rebirthManager;
    }

    public TitleManager getTitleManager() {
        return titleManager;
    }

    public CompanionManager getCompanionManager() {
        return companionManager;
    }

    public boolean isDebugMode() {
        return debugMode;
    }

    public void setDebugMode(boolean debugMode) {
        this.debugMode = debugMode;
        Logger.setDebugMode(debugMode);
        configManager.getMainConfig().set("general.debug", debugMode);
        configManager.saveMainConfig();
    }
}
