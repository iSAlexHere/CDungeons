package net.celestialmc.dungeons.leaderboard;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.currency.Currency;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Cached leaderboards: kills, level, rebirths and one per currency. The queries run on the
 * database thread; readers (menus, placeholders, commands) only ever touch the immutable cache.
 */
public final class LeaderboardManager {

    /** Leaderboard type -> column of the players table. Currencies are handled separately. */
    private static final Map<String, String> COLUMNS = Map.of("kills", "kills", "level", "level", "rebirths", "rebirths");

    private record Board(List<TopEntry> entries, Map<UUID, Integer> positions) {
    }

    private final CelestialDungeons plugin;
    private volatile Map<String, Board> boards = Map.of();
    private BukkitTask task;

    public LeaderboardManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        schedule();
    }

    public void schedule() {
        if (task != null) task.cancel();
        long ticks = Math.max(200L, plugin.getConfig().getLong("leaderboards.refresh-seconds", 300) * 20L);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::refresh, 60L, ticks);
    }

    /** kills, level, rebirths + every currency id. */
    public List<String> types() {
        List<String> types = new ArrayList<>(List.of("kills", "level", "rebirths"));
        types.addAll(plugin.currencies().ids());
        return types;
    }

    public boolean isType(String type) {
        return COLUMNS.containsKey(type) || plugin.currencies().exists(type);
    }

    /** Main thread. Flushes online players first so the boards include their current values. */
    public void refresh() {
        plugin.data().saveDirty();
        List<String> columns = new ArrayList<>(COLUMNS.keySet());
        List<String> currencies = new ArrayList<>();
        for (Currency currency : plugin.currencies().all()) currencies.add(currency.id());
        int size = Math.max(1, Math.min(1000, plugin.getConfig().getInt("leaderboards.size", 100)));
        plugin.data().async(() -> {
            Map<String, Board> fresh = new HashMap<>();
            try {
                for (String type : columns) fresh.put(type, board(plugin.data().storage().top(COLUMNS.get(type), null, size)));
                for (String currency : currencies) fresh.put(currency, board(plugin.data().storage().top(null, currency, size)));
                boards = fresh;
            } catch (SQLException e) {
                plugin.getLogger().log(Level.WARNING, "Could not refresh leaderboards", e);
            }
        });
    }

    private static Board board(List<TopEntry> entries) {
        Map<UUID, Integer> positions = new HashMap<>();
        for (int i = 0; i < entries.size(); i++) positions.put(entries.get(i).uuid(), i + 1);
        return new Board(List.copyOf(entries), positions);
    }

    public List<TopEntry> top(String type) {
        Board board = boards.get(type.toLowerCase(Locale.ROOT));
        return board == null ? List.of() : board.entries;
    }

    /** @return the entry at a 1-based position, or null */
    public TopEntry entry(String type, int position) {
        List<TopEntry> entries = top(type);
        return position >= 1 && position <= entries.size() ? entries.get(position - 1) : null;
    }

    /** @return 1-based position, or 0 if the player is not in the cached top */
    public int position(String type, UUID uuid) {
        Board board = boards.get(type.toLowerCase(Locale.ROOT));
        return board == null ? 0 : board.positions.getOrDefault(uuid, 0);
    }
}
