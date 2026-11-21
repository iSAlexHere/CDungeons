package net.celestialmc.dungeons.multiplier;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.MultiplierProvider;
import net.celestialmc.dungeons.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;

/**
 * THE single place where multipliers are computed. Every reward and every hit asks this service,
 * so a new source only ever has to be added here (or registered as a {@link MultiplierProvider}).
 *
 * <p>Sources: enchants (1 + sum of bonuses), rebirth formula, boosters, the highest
 * {@code dungeons.multiplier.<type>.<n>} permission and external providers. With
 * {@code multipliers.mode: MULTIPLICATIVE} (default) the sources are multiplied together; with
 * {@code ADDITIVE} their bonuses are summed (x2 and x3 give x4 instead of x6).</p>
 */
public final class MultiplierService {

    private record Registered(Plugin owner, MultiplierProvider provider) {
    }

    private final CelestialDungeons plugin;
    private final List<Registered> providers = new CopyOnWriteArrayList<>();

    public MultiplierService(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    /**
     * @param player may be null for offline profiles (permission and provider sources are skipped)
     * @param type   "damage", "xp" or a currency id
     */
    public double get(Player player, PlayerData data, String type) {
        boolean additive = "ADDITIVE".equalsIgnoreCase(plugin.getConfig().getString("multipliers.mode", "MULTIPLICATIVE"));
        double total = 1;
        total = combine(total, 1 + plugin.enchants().statBonus(data, type), additive);
        total = combine(total, plugin.rebirths().multiplier(data, type), additive);
        total = combine(total, plugin.boosters().multiplier(data, type), additive);
        if (player != null) {
            total = combine(total, permission(player, type), additive);
            for (Registered registered : providers) {
                try {
                    total = combine(total, registered.provider.getMultiplier(player, type), additive);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "MultiplierProvider of " + registered.owner.getName() + " threw an exception", e);
                }
            }
        }
        return Double.isFinite(total) ? Math.max(0, total) : 1;
    }

    private static double combine(double total, double source, boolean additive) {
        if (Double.isNaN(source) || source < 0) return total;
        return additive ? total + (source - 1) : total * source;
    }

    /** Highest dungeons.multiplier.&lt;type&gt;.&lt;n&gt; node, e.g. dungeons.multiplier.money.2 = x2, ...money.1.5 = x1.5. */
    public double permission(Player player, String type) {
        return Math.max(0, plugin.permissions().highest(player, "dungeons.multiplier." + type + ".", 1.0));
    }

    public void register(Plugin owner, MultiplierProvider provider) {
        providers.add(new Registered(owner, provider));
    }

    public void unregister(MultiplierProvider provider) {
        providers.removeIf(registered -> registered.provider == provider);
    }

    public void unregisterAll(Plugin owner) {
        providers.removeIf(registered -> registered.owner.equals(owner));
    }
}
