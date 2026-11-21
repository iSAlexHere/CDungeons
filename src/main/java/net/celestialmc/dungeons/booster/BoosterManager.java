package net.celestialmc.dungeons.booster;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Temporary multipliers. Global boosters are persisted in their own table as soon as they change;
 * personal boosters are part of the player's profile. Main thread only.
 */
public final class BoosterManager {

    private final CelestialDungeons plugin;
    private final List<Booster> global = new ArrayList<>();

    public BoosterManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        try {
            // One blocking read at startup, before any player can be online.
            global.addAll(plugin.data().storage().loadGlobalBoosters());
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not load global boosters", e);
        }
        Bukkit.getScheduler().runTaskTimer(plugin, this::expire, 20L, 20L);
    }

    private boolean stackable() {
        return plugin.getConfig().getBoolean("boosters.stackable", true);
    }

    public List<Booster> global() {
        return global;
    }

    /** Valid booster targets: every currency, xp, damage and "all". */
    public boolean validTarget(String target) {
        return target.equals("all") || target.equals("xp") || target.equals("damage") || plugin.currencies().exists(target);
    }

    public String targetName(String target) {
        if (plugin.currencies().exists(target)) return plugin.currencies().get(target).displayName();
        return plugin.messages().raw("booster.target-" + target);
    }

    /** Combined booster multiplier (personal x global) for "damage", "xp" or a currency id. */
    public double multiplier(PlayerData data, String type) {
        if (global.isEmpty() && data.boosters().isEmpty()) return 1;
        boolean stack = stackable();
        return combine(data.boosters(), type, stack) * combine(global, type, stack);
    }

    /** stackable: bonuses add up (x2 + x1.5 = x2.5). Otherwise only the strongest active booster counts. */
    private static double combine(List<Booster> boosters, String type, boolean stack) {
        double result = 1;
        for (Booster booster : boosters) {
            if (booster.expired() || !booster.appliesTo(type)) continue;
            if (stack) result += booster.multiplier() - 1;
            else result = Math.max(result, booster.multiplier());
        }
        return result;
    }

    /** Adds time to an identical booster (same target and multiplier) or creates a new one. */
    private static Booster merge(List<Booster> list, String target, double multiplier, long durationMs, String source) {
        for (Booster booster : list) {
            if (!booster.expired() && booster.target().equals(target) && Math.abs(booster.multiplier() - multiplier) < 1e-9) {
                booster.extend(durationMs);
                return booster;
            }
        }
        Booster booster = new Booster(UUID.randomUUID().toString(), target, multiplier, System.currentTimeMillis() + durationMs, source);
        list.add(booster);
        return booster;
    }

    public void givePersonal(PlayerData data, String target, double multiplier, long durationMs, String source) {
        data.boosters().removeIf(Booster::expired);
        merge(data.boosters(), target, multiplier, durationMs, source);
        data.markDirty();
        Player player = Bukkit.getPlayer(data.uuid());
        if (player != null) {
            plugin.messages().send(player, "booster.received", "multiplier", NumberFormatter.format(multiplier),
                    "target", targetName(target), "time", Text.duration(durationMs));
            Text.sound(player, plugin.getConfig().getString("sounds.booster"));
        }
    }

    public void giveGlobal(String target, double multiplier, long durationMs, String source) {
        merge(global, target, multiplier, durationMs, source);
        saveGlobal();
        String broadcast = plugin.messages().raw("booster.global-started", "multiplier", NumberFormatter.format(multiplier),
                "target", targetName(target), "time", Text.duration(durationMs), "source", source == null ? "" : source);
        if (!broadcast.isEmpty()) Bukkit.broadcast(Text.mm(broadcast));
    }

    public void clearGlobal() {
        global.clear();
        saveGlobal();
    }

    private void saveGlobal() {
        List<Booster> copy = new ArrayList<>(global.size());
        for (Booster booster : global) copy.add(booster.copy());
        plugin.data().async(() -> {
            try {
                plugin.data().storage().saveGlobalBoosters(copy);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not save global boosters", e);
            }
        });
    }

    /** Once per second: drop expired boosters and tell the affected players. */
    private void expire() {
        boolean changed = false;
        for (Iterator<Booster> iterator = global.iterator(); iterator.hasNext(); ) {
            Booster booster = iterator.next();
            if (!booster.expired()) continue;
            iterator.remove();
            changed = true;
            String broadcast = plugin.messages().raw("booster.global-expired", "multiplier", NumberFormatter.format(booster.multiplier()),
                    "target", targetName(booster.target()));
            if (!broadcast.isEmpty()) Bukkit.broadcast(Text.mm(broadcast));
        }
        if (changed) saveGlobal();

        for (PlayerData data : plugin.data().loaded()) {
            if (data.boosters().isEmpty()) continue;
            for (Iterator<Booster> iterator = data.boosters().iterator(); iterator.hasNext(); ) {
                Booster booster = iterator.next();
                if (!booster.expired()) continue;
                iterator.remove();
                data.markDirty();
                Player player = Bukkit.getPlayer(data.uuid());
                if (player != null) {
                    plugin.messages().send(player, "booster.expired", "multiplier", NumberFormatter.format(booster.multiplier()),
                            "target", targetName(booster.target()));
                }
            }
        }
    }
}
