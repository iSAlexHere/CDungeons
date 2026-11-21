package net.celestialmc.dungeons.api;

import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.mob.ActiveMob;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Public entry point for addons. Obtain it with {@link #get()} (or directly from the Bukkit
 * ServicesManager) after CelestialDungeons has enabled; declare {@code depend: [CelestialDungeons]}.
 *
 * <p><b>Threading:</b> every method must be called from the server main thread.</p>
 * <p><b>Online only:</b> methods taking a UUID work on loaded (online) profiles. Getters return 0
 * and mutators return false for players that are not online - check {@link #isLoaded(UUID)}.</p>
 */
public interface DungeonsAPI {

    /** @throws IllegalStateException if CelestialDungeons is not enabled */
    static @NotNull DungeonsAPI get() {
        DungeonsAPI api = Bukkit.getServicesManager().load(DungeonsAPI.class);
        if (api == null) throw new IllegalStateException("CelestialDungeons is not enabled");
        return api;
    }

    boolean isLoaded(@NotNull UUID player);

    // ---- currencies -----------------------------------------------------------------------------

    /** Ids of all currencies: money, souls, gems and any added in config.yml. */
    @NotNull Set<String> getCurrencies();

    double getBalance(@NotNull UUID player, @NotNull String currency);

    boolean setBalance(@NotNull UUID player, @NotNull String currency, double amount);

    /** Adds the exact amount (no multipliers). */
    boolean addBalance(@NotNull UUID player, @NotNull String currency, double amount);

    /** @return false (and nothing is removed) if the player cannot afford the amount */
    boolean takeBalance(@NotNull UUID player, @NotNull String currency, double amount);

    /** Short format using the server's configured suffixes: 1234567 -> "1.23M". */
    @NotNull String formatNumber(double value);

    // ---- progression ----------------------------------------------------------------------------

    int getLevel(@NotNull UUID player);

    boolean setLevel(@NotNull UUID player, int level);

    double getXp(@NotNull UUID player);

    /** Adds the exact xp amount (no multipliers) and processes level-ups, rewards and auto-rebirth. */
    void addXp(@NotNull Player player, double amount);

    int getRebirths(@NotNull UUID player);

    boolean setRebirths(@NotNull UUID player, int rebirths);

    double getRebirthPoints(@NotNull UUID player);

    boolean setRebirthPoints(@NotNull UUID player, double points);

    /** Spend rebirth points (perk shops). @return false if the player has fewer points */
    boolean takeRebirthPoints(@NotNull UUID player, double points);

    long getKills(@NotNull UUID player);

    // ---- enchants -------------------------------------------------------------------------------

    int getEnchantLevel(@NotNull UUID player, @NotNull String enchant);

    /** Sets the level (clamped to 0..max) and refreshes the sword lore. */
    boolean setEnchantLevel(@NotNull UUID player, @NotNull String enchant, int level);

    @Nullable Enchant getEnchant(@NotNull String id);

    @NotNull Collection<Enchant> getEnchants();

    /**
     * Registers a custom enchant. It shows up in the enchant menu and on the sword, and can be
     * rebalanced by adding a section with its id to enchants.yml.
     *
     * @return false if the id is already taken
     */
    boolean registerEnchant(@NotNull Plugin owner, @NotNull Enchant enchant);

    void unregisterEnchant(@NotNull String id);

    // ---- zones ----------------------------------------------------------------------------------

    @NotNull Collection<Dungeon> getDungeons();

    @Nullable Dungeon getDungeon(@NotNull String id);

    /** @return the zone the player is currently fighting in, or null */
    @Nullable Dungeon getCurrentDungeon(@NotNull Player player);

    /** The player's own living mobs (and boss) in their current zone; empty if not in a zone. */
    @NotNull List<ActiveMob> getMobs(@NotNull Player player);

    /** Same checks as /dungeon &lt;zone&gt;: requirements, unlock cost, DungeonEnterEvent. */
    boolean enterDungeon(@NotNull Player player, @NotNull String dungeonId);

    void leaveDungeon(@NotNull Player player);

    /**
     * Deals damage to one of the player's mobs on their behalf (pet attacks, totems...). Fires
     * DungeonMobDamageEvent with cause CUSTOM and pays normal rewards if the mob dies.
     *
     * @return true if the mob died
     */
    boolean damageMob(@NotNull Player player, @NotNull ActiveMob mob, double damage);

    // ---- multipliers and boosters ---------------------------------------------------------------

    /**
     * The final multiplier from the unified calculation (enchants, rebirth, boosters, permissions
     * and providers).
     *
     * @param type "damage", "xp" or a currency id
     */
    double getMultiplier(@NotNull Player player, @NotNull String type);

    /** Providers are removed automatically when the owning plugin disables. */
    void registerMultiplierProvider(@NotNull Plugin owner, @NotNull MultiplierProvider provider);

    void unregisterMultiplierProvider(@NotNull MultiplierProvider provider);

    /**
     * @param player the receiver, or null for a global booster
     * @param target a currency id, "xp", "damage" or "all"
     * @return false if the target is invalid or the player is not online
     */
    boolean giveBooster(@Nullable UUID player, @NotNull String target, double multiplier, @NotNull Duration duration);
}
