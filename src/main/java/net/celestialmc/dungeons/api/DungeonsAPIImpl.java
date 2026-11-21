package net.celestialmc.dungeons.api;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonLeaveEvent;
import net.celestialmc.dungeons.api.event.DungeonMobDamageEvent;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.dungeon.DungeonSession;
import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.mob.ActiveMob;
import net.celestialmc.dungeons.util.NumberFormatter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Implementation registered in the ServicesManager. Addons should only use {@link DungeonsAPI}. */
public final class DungeonsAPIImpl implements DungeonsAPI {

    private final CelestialDungeons plugin;

    public DungeonsAPIImpl(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    private PlayerData data(UUID uuid) {
        return plugin.data().get(uuid);
    }

    private static String key(String id) {
        return id.toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean isLoaded(@NotNull UUID player) {
        return data(player) != null;
    }

    @Override
    public @NotNull Set<String> getCurrencies() {
        return Collections.unmodifiableSet(plugin.currencies().ids());
    }

    @Override
    public double getBalance(@NotNull UUID player, @NotNull String currency) {
        PlayerData data = data(player);
        return data == null ? 0 : data.balance(key(currency));
    }

    @Override
    public boolean setBalance(@NotNull UUID player, @NotNull String currency, double amount) {
        PlayerData data = data(player);
        if (data == null || !plugin.currencies().exists(currency)) return false;
        data.setBalance(key(currency), amount);
        return true;
    }

    @Override
    public boolean addBalance(@NotNull UUID player, @NotNull String currency, double amount) {
        PlayerData data = data(player);
        if (data == null || !plugin.currencies().exists(currency) || amount < 0) return false;
        data.add(key(currency), amount);
        return true;
    }

    @Override
    public boolean takeBalance(@NotNull UUID player, @NotNull String currency, double amount) {
        PlayerData data = data(player);
        return data != null && plugin.currencies().exists(currency) && amount >= 0 && data.take(key(currency), amount);
    }

    @Override
    public @NotNull String formatNumber(double value) {
        return NumberFormatter.format(value);
    }

    @Override
    public int getLevel(@NotNull UUID player) {
        PlayerData data = data(player);
        return data == null ? 0 : data.level();
    }

    @Override
    public boolean setLevel(@NotNull UUID player, int level) {
        PlayerData data = data(player);
        if (data == null) return false;
        plugin.levels().setLevel(data, level);
        return true;
    }

    @Override
    public double getXp(@NotNull UUID player) {
        PlayerData data = data(player);
        return data == null ? 0 : data.xp();
    }

    @Override
    public void addXp(@NotNull Player player, double amount) {
        PlayerData data = plugin.data().get(player);
        if (data != null) plugin.levels().addXp(player, data, amount);
    }

    @Override
    public int getRebirths(@NotNull UUID player) {
        PlayerData data = data(player);
        return data == null ? 0 : data.rebirths();
    }

    @Override
    public boolean setRebirths(@NotNull UUID player, int rebirths) {
        PlayerData data = data(player);
        if (data == null) return false;
        data.setRebirths(rebirths);
        return true;
    }

    @Override
    public double getRebirthPoints(@NotNull UUID player) {
        PlayerData data = data(player);
        return data == null ? 0 : data.rebirthPoints();
    }

    @Override
    public boolean setRebirthPoints(@NotNull UUID player, double points) {
        PlayerData data = data(player);
        if (data == null) return false;
        data.setRebirthPoints(points);
        return true;
    }

    @Override
    public boolean takeRebirthPoints(@NotNull UUID player, double points) {
        PlayerData data = data(player);
        if (data == null || points < 0 || data.rebirthPoints() < points) return false;
        data.setRebirthPoints(data.rebirthPoints() - points);
        return true;
    }

    @Override
    public long getKills(@NotNull UUID player) {
        PlayerData data = data(player);
        return data == null ? 0 : data.kills();
    }

    @Override
    public int getEnchantLevel(@NotNull UUID player, @NotNull String enchant) {
        PlayerData data = data(player);
        return data == null ? 0 : data.enchantLevel(key(enchant));
    }

    @Override
    public boolean setEnchantLevel(@NotNull UUID player, @NotNull String enchant, int level) {
        PlayerData data = data(player);
        Enchant found = plugin.enchants().get(enchant);
        if (data == null || found == null) return false;
        data.setEnchantLevel(found.id(), Math.max(0, Math.min(found.maxLevel(), level)));
        Player online = Bukkit.getPlayer(player);
        if (online != null) plugin.swords().update(online);
        return true;
    }

    @Override
    public @Nullable Enchant getEnchant(@NotNull String id) {
        return plugin.enchants().get(id);
    }

    @Override
    public @NotNull Collection<Enchant> getEnchants() {
        return Collections.unmodifiableCollection(plugin.enchants().all());
    }

    @Override
    public boolean registerEnchant(@NotNull Plugin owner, @NotNull Enchant enchant) {
        return plugin.enchants().register(owner, enchant);
    }

    @Override
    public void unregisterEnchant(@NotNull String id) {
        plugin.enchants().unregister(id);
    }

    @Override
    public @NotNull Collection<Dungeon> getDungeons() {
        return Collections.unmodifiableCollection(plugin.dungeons().all());
    }

    @Override
    public @Nullable Dungeon getDungeon(@NotNull String id) {
        return plugin.dungeons().get(id);
    }

    @Override
    public @Nullable Dungeon getCurrentDungeon(@NotNull Player player) {
        DungeonSession session = plugin.dungeons().session(player);
        return session == null ? null : session.dungeon();
    }

    @Override
    public @NotNull List<ActiveMob> getMobs(@NotNull Player player) {
        DungeonSession session = plugin.dungeons().session(player);
        return session == null ? List.of() : session.targets();
    }

    @Override
    public boolean enterDungeon(@NotNull Player player, @NotNull String dungeonId) {
        Dungeon dungeon = plugin.dungeons().get(dungeonId);
        return dungeon != null && plugin.dungeons().enter(player, dungeon);
    }

    @Override
    public void leaveDungeon(@NotNull Player player) {
        plugin.dungeons().leave(player, DungeonLeaveEvent.Reason.PLUGIN, true);
    }

    @Override
    public boolean damageMob(@NotNull Player player, @NotNull ActiveMob mob, double damage) {
        PlayerData data = plugin.data().get(player);
        DungeonSession session = plugin.dungeons().session(player);
        if (data == null || session == null || !mob.owner().equals(player.getUniqueId())) return false;
        return plugin.combat().damage(player, data, session, mob, damage, false, DungeonMobDamageEvent.Cause.CUSTOM);
    }

    @Override
    public double getMultiplier(@NotNull Player player, @NotNull String type) {
        PlayerData data = plugin.data().get(player);
        return data == null ? 1 : plugin.multipliers().get(player, data, key(type));
    }

    @Override
    public void registerMultiplierProvider(@NotNull Plugin owner, @NotNull MultiplierProvider provider) {
        plugin.multipliers().register(owner, provider);
    }

    @Override
    public void unregisterMultiplierProvider(@NotNull MultiplierProvider provider) {
        plugin.multipliers().unregister(provider);
    }

    @Override
    public boolean giveBooster(@Nullable UUID player, @NotNull String target, double multiplier, @NotNull Duration duration) {
        String id = key(target);
        if (!plugin.boosters().validTarget(id) || multiplier <= 0 || duration.isNegative() || duration.isZero()) return false;
        if (player == null) {
            plugin.boosters().giveGlobal(id, multiplier, duration.toMillis(), "API");
            return true;
        }
        PlayerData data = data(player);
        if (data == null) return false;
        plugin.boosters().givePersonal(data, id, multiplier, duration.toMillis(), "API");
        return true;
    }
}
