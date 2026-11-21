package net.celestialmc.dungeons.rebirth;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonLeaveEvent;
import net.celestialmc.dungeons.api.event.PlayerRebirthEvent;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.dungeon.DungeonSession;
import net.celestialmc.dungeons.util.Cfg;
import net.celestialmc.dungeons.util.Formula;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Rebirth (prestige): trade progress for a permanent multiplier and rebirth points.
 * Formulas use the variable {@code rebirths} (the player's current count).
 */
public final class RebirthManager {

    private final CelestialDungeons plugin;
    private boolean enabled = true;
    private int max = 1000;
    private Formula requiredLevel = Formula.parse("80 + 5 * rebirths");
    private Formula points = Formula.constant(1);
    private Formula cost = Formula.constant(0);
    private String costCurrency = "money";
    private boolean resetLevel = true;
    private boolean resetEnchants = true;
    private boolean resetZones = true;
    private Set<String> resetCurrencies = Set.of("money");
    private Set<String> keepEnchants = Set.of();
    private final Map<String, Formula> multipliers = new HashMap<>();
    private List<String> commands = List.of();

    public RebirthManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("rebirth");
        enabled = section == null || section.getBoolean("enabled", true);
        max = section == null ? 1000 : Math.max(0, section.getInt("max", 1000));
        requiredLevel = Cfg.formula(section, "required-level", "80 + 5 * rebirths", plugin.getLogger());
        points = Cfg.formula(section, "points", "1", plugin.getLogger());
        cost = Cfg.formula(section, "cost.amount", "0", plugin.getLogger());
        costCurrency = section == null ? "money" : section.getString("cost.currency", "money").toLowerCase(Locale.ROOT);
        resetLevel = section == null || section.getBoolean("reset.level", true);
        resetEnchants = section == null || section.getBoolean("reset.enchants", true);
        resetZones = section == null || section.getBoolean("reset.zones", true);
        resetCurrencies = lower(section == null ? List.of("money") : section.getStringList("reset.currencies"));
        keepEnchants = lower(section == null ? List.of() : section.getStringList("reset.keep-enchants"));
        commands = section == null ? List.of() : List.copyOf(section.getStringList("commands"));
        multipliers.clear();
        ConfigurationSection multiplierSection = section == null ? null : section.getConfigurationSection("multipliers");
        if (multiplierSection != null) {
            for (String key : multiplierSection.getKeys(false)) {
                multipliers.put(key.toLowerCase(Locale.ROOT), Cfg.formula(multiplierSection, key, "1", plugin.getLogger()));
            }
        }
    }

    private static Set<String> lower(List<String> list) {
        Set<String> set = new HashSet<>();
        for (String entry : list) set.add(entry.toLowerCase(Locale.ROOT));
        return set;
    }

    public boolean enabled() {
        return enabled;
    }

    public int max() {
        return max;
    }

    public int requiredLevel(PlayerData data) {
        return (int) Math.max(1, Math.min(plugin.levels().maxLevel(), Math.ceil(requiredLevel.eval("rebirths", data.rebirths()))));
    }

    public double cost(PlayerData data) {
        return Math.max(0, cost.eval("rebirths", data.rebirths()));
    }

    public String costCurrency() {
        return costCurrency;
    }

    public double points(PlayerData data) {
        return Math.max(0, points.eval("rebirths", data.rebirths()));
    }

    /** Permanent multiplier for "damage", "xp" or a currency id at the player's rebirth count. */
    public double multiplier(PlayerData data, String type) {
        return multiplierAt(data.rebirths(), type);
    }

    public double multiplierAt(int rebirths, String type) {
        if (rebirths <= 0) return 1;
        Formula formula = multipliers.get(type);
        return formula == null ? 1 : Math.max(0, formula.eval("rebirths", rebirths));
    }

    public boolean canRebirth(PlayerData data) {
        return enabled && data.rebirths() < max && data.level() >= requiredLevel(data)
                && data.balance(costCurrency) >= cost(data);
    }

    /** Runs after a level-up: rebirths automatically if the player opted in and has the permission. */
    public void tryAuto(Player player, PlayerData data) {
        if (data.autoRebirth() && player.hasPermission("dungeons.autorebirth") && canRebirth(data)) {
            rebirth(player, true);
        }
    }

    /** @return true if the rebirth happened */
    public boolean rebirth(Player player, boolean automatic) {
        PlayerData data = plugin.data().get(player);
        if (data == null) return false;
        if (!enabled) {
            plugin.messages().send(player, "rebirth.disabled");
            return false;
        }
        if (data.rebirths() >= max) {
            plugin.messages().send(player, "rebirth.maxed");
            return false;
        }
        int needed = requiredLevel(data);
        if (data.level() < needed) {
            plugin.messages().send(player, "rebirth.level-required", "level", String.valueOf(needed), "current", String.valueOf(data.level()));
            Text.sound(player, plugin.getConfig().getString("sounds.error"));
            return false;
        }
        double price = cost(data);
        if (data.balance(costCurrency) < price) {
            plugin.messages().send(player, "rebirth.cannot-afford", "cost", plugin.currencies().display(costCurrency, price));
            Text.sound(player, plugin.getConfig().getString("sounds.error"));
            return false;
        }
        int oldRebirths = data.rebirths();
        PlayerRebirthEvent event = new PlayerRebirthEvent(player, oldRebirths, oldRebirths + 1, points(data), automatic);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || !data.take(costCurrency, price)) return false;

        data.setRebirths(oldRebirths + 1);
        data.setRebirthPoints(data.rebirthPoints() + event.getPoints());
        if (resetLevel) {
            data.setLevel(1);
            data.setXp(0);
        }
        for (String currency : resetCurrencies) {
            if (plugin.currencies().exists(currency)) data.setBalance(currency, plugin.currencies().get(currency).starting());
        }
        if (resetEnchants) {
            for (String enchant : List.copyOf(data.enchants().keySet())) {
                if (!keepEnchants.contains(enchant)) data.setEnchantLevel(enchant, 0);
            }
        }
        if (resetZones) {
            data.unlockedZones().clear();
            data.markDirty();
            relocate(player, data);
        }
        plugin.swords().update(player);
        for (String command : commands) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), Text.replace(command, "player", player.getName(),
                    "rebirths", String.valueOf(data.rebirths())));
        }
        plugin.messages().send(player, "rebirth.success", "rebirths", String.valueOf(data.rebirths()),
                "points", NumberFormatter.format(event.getPoints()),
                "multiplier", NumberFormatter.format(multiplier(data, "money")));
        Text.sound(player, plugin.getConfig().getString("sounds.rebirth"));
        return true;
    }

    /** After zones were re-locked: move the player to the first zone they can still use. */
    private void relocate(Player player, PlayerData data) {
        DungeonSession session = plugin.dungeons().session(player);
        if (session == null || plugin.dungeons().meetsRequirements(data, session.dungeon()) && session.dungeon().costAmount() <= 0) {
            if (session != null) data.unlockZone(session.dungeon().id());
            return;
        }
        for (Dungeon dungeon : plugin.dungeons().all()) {
            if (dungeon.isReady() && plugin.dungeons().meetsRequirements(data, dungeon) && dungeon.costAmount() <= 0) {
                if (plugin.dungeons().enter(player, dungeon)) return;
            }
        }
        plugin.dungeons().leave(player, DungeonLeaveEvent.Reason.PLUGIN, true);
    }
}
