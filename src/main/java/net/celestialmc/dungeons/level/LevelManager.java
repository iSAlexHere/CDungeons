package net.celestialmc.dungeons.level;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.PlayerLevelUpEvent;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.util.Cfg;
import net.celestialmc.dungeons.util.Formula;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Dungeon levels: xp curve from a formula and command rewards per level. */
public final class LevelManager {

    /** Upper bound of level-ups processed for a single xp gain, so a bad formula cannot freeze the server. */
    private static final int MAX_LEVELS_PER_GAIN = 1000;

    private final CelestialDungeons plugin;
    private Formula required = Formula.parse("40 * level ^ 1.8");
    private int maxLevel = 1000;
    private List<String> everyLevel = List.of();
    private final Map<Integer, List<String>> interval = new HashMap<>();
    private final Map<Integer, List<String>> exact = new HashMap<>();

    public LevelManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("levels");
        required = Cfg.formula(section, "xp-formula", "40 * level ^ 1.8", plugin.getLogger());
        maxLevel = section == null ? 1000 : Math.max(1, section.getInt("max-level", 1000));
        everyLevel = section == null ? List.of() : List.copyOf(section.getStringList("rewards.every"));
        readRewards(section, "rewards.interval", interval);
        readRewards(section, "rewards.exact", exact);
    }

    private void readRewards(ConfigurationSection section, String path, Map<Integer, List<String>> target) {
        target.clear();
        ConfigurationSection rewards = section == null ? null : section.getConfigurationSection(path);
        if (rewards == null) return;
        for (String key : rewards.getKeys(false)) {
            try {
                int level = Integer.parseInt(key);
                if (level > 0) target.put(level, List.copyOf(rewards.getStringList(key)));
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("config.yml: levels." + path + "." + key + " is not a number");
            }
        }
    }

    public int maxLevel() {
        return maxLevel;
    }

    /** XP needed to go from {@code level} to {@code level + 1}. Never below 1. */
    public double required(int level) {
        double value = required.eval("level", level);
        return Double.isFinite(value) ? Math.max(1, value) : Double.MAX_VALUE;
    }

    public void addXp(Player player, PlayerData data, double amount) {
        if (amount <= 0 || Double.isNaN(amount) || data.level() >= maxLevel) return;
        int oldLevel = data.level();
        int level = oldLevel;
        double xp = data.xp() + amount;
        int guard = 0;
        while (level < maxLevel && guard++ < MAX_LEVELS_PER_GAIN) {
            double needed = required(level);
            if (xp < needed) break;
            xp -= needed;
            level++;
        }
        data.setXp(level >= maxLevel ? 0 : xp);
        if (level == oldLevel) return;
        data.setLevel(level);
        levelUp(player, oldLevel, level);
        plugin.rebirths().tryAuto(player, data);
    }

    /** Admin: sets the level directly, without rewards. */
    public void setLevel(PlayerData data, int level) {
        data.setLevel(Math.max(1, Math.min(maxLevel, level)));
        data.setXp(0);
    }

    private void levelUp(Player player, int oldLevel, int newLevel) {
        Bukkit.getPluginManager().callEvent(new PlayerLevelUpEvent(player, oldLevel, newLevel));
        for (int level = oldLevel + 1; level <= newLevel; level++) {
            run(player, level, everyLevel);
            for (Map.Entry<Integer, List<String>> entry : interval.entrySet()) {
                if (level % entry.getKey() == 0) run(player, level, entry.getValue());
            }
            List<String> commands = exact.get(level);
            if (commands != null) run(player, level, commands);
        }
        plugin.messages().send(player, "level.up", "level", String.valueOf(newLevel), "old", String.valueOf(oldLevel));
        Text.sound(player, plugin.getConfig().getString("sounds.level-up"));
    }

    private void run(Player player, int level, List<String> commands) {
        for (String command : commands) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                    Text.replace(command, "player", player.getName(), "level", String.valueOf(level)));
        }
    }
}
