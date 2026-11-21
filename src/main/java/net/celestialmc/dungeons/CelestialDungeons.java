package net.celestialmc.dungeons;

import net.celestialmc.dungeons.api.DungeonsAPI;
import net.celestialmc.dungeons.api.DungeonsAPIImpl;
import net.celestialmc.dungeons.booster.BoosterManager;
import net.celestialmc.dungeons.command.AdminCommand;
import net.celestialmc.dungeons.command.PlayerCommands;
import net.celestialmc.dungeons.config.Messages;
import net.celestialmc.dungeons.currency.CurrencyManager;
import net.celestialmc.dungeons.data.ConnectionListener;
import net.celestialmc.dungeons.data.DataManager;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.display.Placeholders;
import net.celestialmc.dungeons.display.RewardDisplay;
import net.celestialmc.dungeons.display.ScoreboardManager;
import net.celestialmc.dungeons.dungeon.AutoFightManager;
import net.celestialmc.dungeons.dungeon.DungeonListener;
import net.celestialmc.dungeons.dungeon.DungeonManager;
import net.celestialmc.dungeons.enchant.EnchantManager;
import net.celestialmc.dungeons.gui.GuiManager;
import net.celestialmc.dungeons.hook.PapiHook;
import net.celestialmc.dungeons.leaderboard.LeaderboardManager;
import net.celestialmc.dungeons.level.LevelManager;
import net.celestialmc.dungeons.mob.CombatManager;
import net.celestialmc.dungeons.mob.MobListener;
import net.celestialmc.dungeons.mob.MobManager;
import net.celestialmc.dungeons.multiplier.MultiplierService;
import net.celestialmc.dungeons.rebirth.RebirthManager;
import net.celestialmc.dungeons.sword.SwordListener;
import net.celestialmc.dungeons.sword.SwordManager;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.PermissionCache;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Level;

/** Plugin entry point: wires the managers together and owns the enable / reload / disable order. */
public class CelestialDungeons extends JavaPlugin {

    private Messages messages;
    private CurrencyManager currencies;
    private PermissionCache permissions;
    private DataManager data;
    private MultiplierService multipliers;
    private LevelManager levels;
    private RebirthManager rebirths;
    private BoosterManager boosters;
    private EnchantManager enchants;
    private SwordManager swords;
    private MobManager mobs;
    private CombatManager combat;
    private DungeonManager dungeons;
    private AutoFightManager autofight;
    private RewardDisplay rewards;
    private Placeholders placeholders;
    private ScoreboardManager scoreboards;
    private LeaderboardManager leaderboards;
    private GuiManager guis;
    private boolean ready;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveDefault("messages.yml");
        saveDefault("dungeons.yml");
        saveDefault("enchants.yml");
        for (String gui : GuiManager.DEFAULTS) saveDefault("guis/" + gui + ".yml");
        configureNumbers();

        messages = new Messages(this);
        currencies = new CurrencyManager(this);
        permissions = new PermissionCache();
        data = new DataManager(this);
        try {
            data.start();
        } catch (Exception e) {
            // Without storage nothing can be saved: refuse to run rather than let players lose progress.
            getLogger().log(Level.SEVERE, "Could not connect to the database. Disabling CelestialDungeons.", e);
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        multipliers = new MultiplierService(this);
        levels = new LevelManager(this);
        rebirths = new RebirthManager(this);
        boosters = new BoosterManager(this);
        enchants = new EnchantManager(this);
        placeholders = new Placeholders(this);
        swords = new SwordManager(this);
        mobs = new MobManager(this);
        combat = new CombatManager(this);
        dungeons = new DungeonManager(this);
        autofight = new AutoFightManager(this);
        rewards = new RewardDisplay(this);
        scoreboards = new ScoreboardManager(this);
        leaderboards = new LeaderboardManager(this);
        guis = new GuiManager(this);

        ConnectionListener connections = new ConnectionListener(this);
        Bukkit.getPluginManager().registerEvents(connections, this);
        Bukkit.getPluginManager().registerEvents(new MobListener(this), this);
        Bukkit.getPluginManager().registerEvents(new DungeonListener(this), this);
        Bukkit.getPluginManager().registerEvents(new SwordListener(this), this);
        Bukkit.getPluginManager().registerEvents(guis, this);

        PlayerCommands playerCommands = new PlayerCommands(this);
        for (String name : new String[]{"dungeons", "dungeon", "enchants", "rebirth", "autofight", "boosters", "stats", "dtop"}) {
            register(name, playerCommands);
        }
        register("dcadmin", new AdminCommand(this));

        Bukkit.getServicesManager().register(DungeonsAPI.class, new DungeonsAPIImpl(this), this, ServicePriority.Normal);
        PapiHook.init(this);
        ready = true;

        // Players already online (plugin loaded at runtime): load them now, blocking once.
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerData loaded = data.loadNow(player);
            if (loaded != null) connections.setup(player, loaded);
            else player.kick(messages.get("general.data-load-failed"));
        }
        getLogger().info("Enabled with " + dungeons.all().size() + " zones, " + enchants.all().size() + " enchants and "
                + currencies.all().size() + " currencies (" + (data.isMysql() ? "MySQL" : "SQLite") + ").");
    }

    @Override
    public void onDisable() {
        if (!ready) {
            if (data != null) data.shutdown();
            return;
        }
        ready = false;
        // Remove every mob and session first, then flush all profiles synchronously. Saving is in a
        // finally block: whatever else goes wrong during shutdown, player data must reach the disk.
        try {
            guis.closeAll();
            dungeons.shutdown();
            scoreboards.shutdown();
            PapiHook.shutdown();
            Bukkit.getServicesManager().unregisterAll(this);
            Bukkit.getScheduler().cancelTasks(this);
        } catch (RuntimeException e) {
            getLogger().log(Level.SEVERE, "Error while shutting down", e);
        } finally {
            data.shutdown();
        }
    }

    /**
     * /dcadmin reload. Re-reads every config file in dependency order. Player profiles, sessions
     * and their mobs are untouched; sessions are only re-pointed at the reloaded zone objects.
     */
    public void reloadAll() {
        reloadConfig();
        configureNumbers();
        messages.reload();
        currencies.load();
        levels.load();
        rebirths.load();
        enchants.load();
        dungeons.load();
        guis.load();
        scoreboards.reload();
        leaderboards.schedule();
        data.scheduleAutosave();
        for (Player player : Bukkit.getOnlinePlayers()) swords.update(player);
    }

    private void configureNumbers() {
        NumberFormatter.configure(getConfig().getStringList("number-format.suffixes"), getConfig().getInt("number-format.decimals", 2));
    }

    private void saveDefault(String path) {
        if (!new File(getDataFolder(), path).exists()) saveResource(path, false);
    }

    private void register(String name, TabExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().warning("Command '" + name + "' is missing from plugin.yml");
            return;
        }
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

    public Messages messages() {
        return messages;
    }

    public CurrencyManager currencies() {
        return currencies;
    }

    public PermissionCache permissions() {
        return permissions;
    }

    public DataManager data() {
        return data;
    }

    public MultiplierService multipliers() {
        return multipliers;
    }

    public LevelManager levels() {
        return levels;
    }

    public RebirthManager rebirths() {
        return rebirths;
    }

    public BoosterManager boosters() {
        return boosters;
    }

    public EnchantManager enchants() {
        return enchants;
    }

    public SwordManager swords() {
        return swords;
    }

    public MobManager mobs() {
        return mobs;
    }

    public CombatManager combat() {
        return combat;
    }

    public DungeonManager dungeons() {
        return dungeons;
    }

    public AutoFightManager autofight() {
        return autofight;
    }

    public RewardDisplay rewards() {
        return rewards;
    }

    public Placeholders placeholders() {
        return placeholders;
    }

    public ScoreboardManager scoreboards() {
        return scoreboards;
    }

    public LeaderboardManager leaderboards() {
        return leaderboards;
    }

    public GuiManager guis() {
        return guis;
    }
}
