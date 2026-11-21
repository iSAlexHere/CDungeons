package net.celestialmc.dungeons.currency;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.util.Cfg;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Registry of currencies. money, souls and gems always exist; more can be added under "currencies" in config.yml. */
public final class CurrencyManager {

    private final CelestialDungeons plugin;
    private volatile Map<String, Currency> currencies = Map.of();

    public CurrencyManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        Map<String, Currency> loaded = new LinkedHashMap<>();
        ConfigurationSection root = plugin.getConfig().getConfigurationSection("currencies");
        if (root != null) {
            for (String key : root.getKeys(false)) {
                ConfigurationSection section = root.getConfigurationSection(key);
                if (section == null) continue;
                String id = key.toLowerCase(Locale.ROOT);
                if (!id.matches("[a-z0-9_]{1,32}")) {
                    plugin.getLogger().warning("Currency id '" + key + "' is invalid (use a-z, 0-9 and _, max 32 chars). Skipped.");
                    continue;
                }
                loaded.put(id, new Currency(id, section.getString("display-name", id),
                        section.getString("format", "<white>{amount} " + id), Math.max(0, Cfg.num(section, "starting-balance", 0))));
            }
        }
        // The core loop depends on these three, so they are guaranteed even if removed from the config.
        loaded.putIfAbsent("money", new Currency("money", "<green>Money", "<green>${amount}", 0));
        loaded.putIfAbsent("souls", new Currency("souls", "<aqua>Souls", "<aqua>{amount} ☠", 0));
        loaded.putIfAbsent("gems", new Currency("gems", "<light_purple>Gems", "<light_purple>{amount} ◆", 0));
        this.currencies = loaded;
    }

    public Currency get(String id) {
        return id == null ? null : currencies.get(id.toLowerCase(Locale.ROOT));
    }

    public boolean exists(String id) {
        return get(id) != null;
    }

    public Collection<Currency> all() {
        return currencies.values();
    }

    public Set<String> ids() {
        return currencies.keySet();
    }

    /** MiniMessage display of an amount, tolerant of unknown ids. */
    public String display(String id, double amount) {
        Currency currency = get(id);
        return currency == null ? net.celestialmc.dungeons.util.NumberFormatter.format(amount) + " " + id : currency.display(amount);
    }
}
