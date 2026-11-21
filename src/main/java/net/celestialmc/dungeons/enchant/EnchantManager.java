package net.celestialmc.dungeons.enchant;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.EnchantProcEvent;
import net.celestialmc.dungeons.api.event.EnchantUpgradeEvent;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.enchant.impl.AreaEnchant;
import net.celestialmc.dungeons.enchant.impl.CommandEnchant;
import net.celestialmc.dungeons.enchant.impl.CriticalEnchant;
import net.celestialmc.dungeons.enchant.impl.CurrencyProcEnchant;
import net.celestialmc.dungeons.enchant.impl.ExecuteEnchant;
import net.celestialmc.dungeons.enchant.impl.SpeedEnchant;
import net.celestialmc.dungeons.enchant.impl.StatEnchant;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Enchant registry (enchants.yml + API registrations), upgrade purchases and proc dispatching. */
public final class EnchantManager {

    public enum UpgradeResult {SUCCESS, MAXED, LOCKED, CANNOT_AFFORD, CANCELLED}

    /** Hard cap on levels bought in one click, to bound the cost loop. */
    private static final int MAX_LEVELS_PER_PURCHASE = 100_000;

    private final CelestialDungeons plugin;
    /** Enchants registered through the API; they survive reloads. */
    private final Map<String, Enchant> apiEnchants = new LinkedHashMap<>();
    private final Map<String, Plugin> apiOwners = new LinkedHashMap<>();
    private Map<String, Enchant> enchants = new LinkedHashMap<>();
    private Map<Enchant.Trigger, List<Enchant>> byTrigger = new EnumMap<>(Enchant.Trigger.class);
    private List<Enchant> stat = List.of();
    private List<Enchant> ticking = List.of();
    private YamlConfiguration config = new YamlConfiguration();

    public EnchantManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        config = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "enchants.yml"));
        Map<String, Enchant> loaded = new LinkedHashMap<>();
        ConfigurationSection root = config.getConfigurationSection("enchants");
        if (root != null) {
            for (String key : root.getKeys(false)) {
                ConfigurationSection section = root.getConfigurationSection(key);
                String id = key.toLowerCase(Locale.ROOT);
                if (section == null || apiEnchants.containsKey(id)) continue; // API enchants are configured below
                String type = section.getString("type", "").toUpperCase(Locale.ROOT);
                Enchant enchant = switch (type) {
                    case "STAT" -> new StatEnchant(id);
                    case "CRITICAL" -> new CriticalEnchant(id);
                    case "LIGHTNING" -> new AreaEnchant(id, AreaEnchant.Style.LIGHTNING);
                    case "EXPLOSION" -> new AreaEnchant(id, AreaEnchant.Style.EXPLOSION);
                    case "EXECUTE" -> new ExecuteEnchant(id);
                    case "CURRENCY_PROC" -> new CurrencyProcEnchant(id);
                    case "SPEED" -> new SpeedEnchant(id);
                    case "COMMAND" -> new CommandEnchant(id);
                    default -> null;
                };
                if (enchant == null) {
                    plugin.getLogger().warning("enchants.yml: '" + key + "' has unknown type '" + type + "'. Skipped.");
                    continue;
                }
                enchant.configure(section);
                if (!plugin.currencies().exists(enchant.currency())) {
                    plugin.getLogger().warning("enchants.yml: '" + key + "' uses unknown currency '" + enchant.currency() + "'. Skipped.");
                    continue;
                }
                if (enchant.enabled()) loaded.put(id, enchant);
            }
        }
        for (Enchant enchant : apiEnchants.values()) {
            ConfigurationSection section = root == null ? null : root.getConfigurationSection(enchant.id());
            if (section != null) enchant.configure(section);
            if (enchant.enabled()) loaded.put(enchant.id(), enchant);
        }
        index(loaded);
    }

    private void index(Map<String, Enchant> loaded) {
        Map<Enchant.Trigger, List<Enchant>> triggers = new EnumMap<>(Enchant.Trigger.class);
        for (Enchant.Trigger trigger : Enchant.Trigger.values()) triggers.put(trigger, new ArrayList<>());
        List<Enchant> tickers = new ArrayList<>();
        for (Enchant enchant : loaded.values()) {
            triggers.get(enchant.trigger()).add(enchant);
            if (enchant.ticks()) tickers.add(enchant);
        }
        this.enchants = loaded;
        this.byTrigger = triggers;
        this.stat = List.copyOf(loaded.values());
        this.ticking = tickers;
    }

    // ---- registry -------------------------------------------------------------------------------

    public Enchant get(String id) {
        return id == null ? null : enchants.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<Enchant> all() {
        return enchants.values();
    }

    /** @return false if an enchant with that id already exists */
    public boolean register(Plugin owner, Enchant enchant) {
        if (enchants.containsKey(enchant.id()) || apiEnchants.containsKey(enchant.id())) return false;
        apiEnchants.put(enchant.id(), enchant);
        apiOwners.put(enchant.id(), owner);
        ConfigurationSection section = config.getConfigurationSection("enchants." + enchant.id());
        if (section != null) enchant.configure(section);
        if (enchant.enabled()) {
            Map<String, Enchant> copy = new LinkedHashMap<>(enchants);
            copy.put(enchant.id(), enchant);
            index(copy);
        }
        return true;
    }

    public void unregister(String id) {
        String key = id.toLowerCase(Locale.ROOT);
        if (apiEnchants.remove(key) == null) return;
        apiOwners.remove(key);
        Map<String, Enchant> copy = new LinkedHashMap<>(enchants);
        copy.remove(key);
        index(copy);
    }

    /** Drops every enchant registered by a plugin that is being disabled. */
    public void unregisterAll(Plugin owner) {
        List<String> owned = new ArrayList<>();
        apiOwners.forEach((id, plugin) -> {
            if (plugin.equals(owner)) owned.add(id);
        });
        owned.forEach(this::unregister);
    }

    // ---- maths ----------------------------------------------------------------------------------

    /** Sum of the additive bonuses all of the player's enchants give to a multiplier type. */
    public double statBonus(PlayerData data, String type) {
        if (data.enchants().isEmpty()) return 0;
        double bonus = 0;
        for (Enchant enchant : stat) {
            int level = data.enchantLevel(enchant.id());
            if (level > 0) bonus += enchant.multiplierBonus(type, Math.min(level, enchant.maxLevel()));
        }
        return bonus;
    }

    public boolean meetsRequirements(PlayerData data, Enchant enchant) {
        return data.level() >= enchant.requiredLevel() && data.rebirths() >= enchant.requiredRebirths();
    }

    // ---- upgrades -------------------------------------------------------------------------------

    /** How many levels a purchase would buy and what it would cost in total. */
    public record Quote(int levels, double cost) {
    }

    /** Simulates buying up to {@code requested} levels with the player's current balance. */
    public Quote quote(PlayerData data, Enchant enchant, int requested) {
        int current = data.enchantLevel(enchant.id());
        double balance = data.balance(enchant.currency());
        int bought = 0;
        double total = 0;
        int limit = Math.min(Math.min(requested, enchant.maxLevel() - current), MAX_LEVELS_PER_PURCHASE);
        while (bought < limit) {
            double price = enchant.cost(current + bought);
            if (total + price > balance) break;
            total += price;
            bought++;
        }
        return new Quote(bought, total);
    }

    /**
     * Buys up to {@code requested} levels, stopping at the max level or when the money runs out.
     * Pass {@link Integer#MAX_VALUE} for "as many as possible".
     */
    public UpgradeResult upgrade(Player player, Enchant enchant, int requested) {
        PlayerData data = plugin.data().get(player);
        if (data == null) return UpgradeResult.CANCELLED;
        int current = data.enchantLevel(enchant.id());
        if (current >= enchant.maxLevel()) {
            plugin.messages().send(player, "enchant.maxed", "enchant", enchant.displayName());
            return UpgradeResult.MAXED;
        }
        if (!meetsRequirements(data, enchant)) {
            plugin.messages().send(player, "enchant.locked", "enchant", enchant.displayName(),
                    "level", String.valueOf(enchant.requiredLevel()), "rebirths", String.valueOf(enchant.requiredRebirths()));
            return UpgradeResult.LOCKED;
        }
        Quote quote = quote(data, enchant, requested);
        int bought = quote.levels();
        double total = quote.cost();
        if (bought == 0) {
            plugin.messages().send(player, "enchant.cannot-afford", "enchant", enchant.displayName(),
                    "cost", plugin.currencies().display(enchant.currency(), enchant.cost(current)));
            Text.sound(player, plugin.getConfig().getString("sounds.error"));
            return UpgradeResult.CANNOT_AFFORD;
        }
        EnchantUpgradeEvent event = new EnchantUpgradeEvent(player, enchant, current, current + bought, total);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return UpgradeResult.CANCELLED;
        // Charge first, then grant: if the (possibly modified) cost cannot be paid nothing changes.
        if (!data.take(enchant.currency(), event.getCost())) {
            plugin.messages().send(player, "enchant.cannot-afford", "enchant", enchant.displayName(),
                    "cost", plugin.currencies().display(enchant.currency(), event.getCost()));
            return UpgradeResult.CANNOT_AFFORD;
        }
        data.setEnchantLevel(enchant.id(), current + bought);
        plugin.swords().update(player);
        plugin.messages().send(player, "enchant.upgraded", "enchant", enchant.displayName(),
                "level", NumberFormatter.commas(current + bought), "amount", NumberFormatter.commas(bought),
                "cost", plugin.currencies().display(enchant.currency(), event.getCost()));
        Text.sound(player, plugin.getConfig().getString("sounds.enchant-upgrade"));
        return UpgradeResult.SUCCESS;
    }

    // ---- procs ----------------------------------------------------------------------------------

    /** Rolls and runs every enchant of the given trigger that the player owns. */
    public void trigger(Enchant.Trigger trigger, EnchantContext context) {
        List<Enchant> list = byTrigger.get(trigger);
        if (list == null || list.isEmpty() || context.data().enchants().isEmpty()) return;
        for (Enchant enchant : list) {
            int level = Math.min(context.data().enchantLevel(enchant.id()), enchant.maxLevel());
            if (level <= 0 || !enchant.canProc(context, level)) continue;
            double chance = enchant.chance(level);
            if (chance < 100 && ThreadLocalRandom.current().nextDouble(100) >= chance) continue;
            EnchantProcEvent event = new EnchantProcEvent(context.player(), enchant, level, enchant.value(level), context.mob());
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) continue;
            context.current(level, event.getValue());
            try {
                enchant.proc(context);
            } catch (RuntimeException e) {
                plugin.getLogger().log(java.util.logging.Level.WARNING, "Enchant '" + enchant.id() + "' threw while proccing", e);
            }
        }
    }

    /** Called twice per second for every player inside a zone. */
    public void tick(Player player, PlayerData data) {
        for (Enchant enchant : ticking) {
            int level = Math.min(data.enchantLevel(enchant.id()), enchant.maxLevel());
            if (level > 0) enchant.tick(player, level);
        }
    }
}
