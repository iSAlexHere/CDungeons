package net.celestialmc.dungeons.data;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.currency.Currency;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Owns the per-player cache and all database scheduling.
 *
 * <h2>Threading model</h2>
 * All SQL runs on ONE dedicated thread. Because that executor is strictly FIFO, a save queued when
 * a player quits is always written before the load queued by their next login, so a fast relog
 * can never read a stale profile (the classic currency-dupe / rollback window).
 *
 * <h2>Login flow</h2>
 * AsyncPlayerPreLoginEvent loads the profile into {@code pending}; PlayerJoinEvent moves it into
 * the live cache. If the login is refused in between, the pending entry simply expires.
 */
public final class DataManager {

    private record Pending(PlayerData data, long sequence, long loadedAt) {
    }

    private final CelestialDungeons plugin;
    private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();
    /** Sequence number of the last quit-save per player, used to detect loads that raced a save. */
    private final Map<UUID, Long> lastQuit = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();
    /** Pending offline edits per lowercase player name. Main thread only. */
    private final Map<String, Deque<Runnable>> offlineEdits = new HashMap<>();
    private Database database;
    private PlayerStorage storage;
    private ExecutorService executor;
    private BukkitTask autosaveTask;

    public DataManager(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    public void start() throws SQLException {
        database = new Database(plugin);
        database.connect();
        storage = new PlayerStorage(database);
        executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "CelestialDungeons-DB");
            thread.setDaemon(true);
            return thread;
        });
        scheduleAutosave();
    }

    public void scheduleAutosave() {
        if (autosaveTask != null) autosaveTask.cancel();
        long ticks = Math.max(20L, plugin.getConfig().getLong("storage.autosave-seconds", 300) * 20L);
        autosaveTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            saveDirty();
            long cutoff = System.currentTimeMillis() - 60_000L;
            pending.values().removeIf(entry -> entry.loadedAt < cutoff);
        }, ticks, ticks);
    }

    public PlayerStorage storage() {
        return storage;
    }

    public boolean isMysql() {
        return database != null && database.isMysql();
    }

    /** Runs a task on the database thread. */
    public void async(Runnable task) {
        if (executor == null || executor.isShutdown()) return;
        executor.execute(() -> {
            try {
                task.run();
            } catch (Throwable t) {
                plugin.getLogger().log(Level.SEVERE, "Database task failed", t);
            }
        });
    }

    private boolean pauseBoosters() {
        return plugin.getConfig().getBoolean("boosters.personal-pause-offline", true);
    }

    // ---- lifecycle of a profile -----------------------------------------------------------------

    /**
     * Called from AsyncPlayerPreLoginEvent (never the main thread). Blocks the login thread until
     * the database thread has loaded the profile.
     *
     * @return false if the profile could not be loaded and the login must be refused
     */
    public boolean preload(UUID uuid, String name) {
        long seq = sequence.incrementAndGet();
        boolean pause = pauseBoosters();
        try {
            PlayerData data = executor.submit(() -> storage.load(uuid, name, pause)).get(20, TimeUnit.SECONDS);
            pending.put(uuid, new Pending(data, seq, System.currentTimeMillis()));
            return true;
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Could not load data for " + name + " (" + uuid + ")", e);
            return false;
        }
    }

    /**
     * Main thread, on join: publishes the preloaded profile.
     *
     * @return the live profile, or null if there is none or it is stale (caller must kick)
     */
    public PlayerData activate(Player player) {
        UUID uuid = player.getUniqueId();
        Pending entry = pending.remove(uuid);
        if (entry == null) return cache.get(uuid);
        // "Logged in from another location": the old session was saved AFTER this profile was read,
        // so using it would roll the player back. Refuse; the next attempt reads fresh data.
        Long quit = lastQuit.get(uuid);
        if (quit != null && quit > entry.sequence) return null;
        lastQuit.remove(uuid);
        PlayerData data = entry.data;
        data.setName(player.getName());
        if (data.isNew()) {
            for (Currency currency : plugin.currencies().all()) {
                if (currency.starting() > 0) data.setBalance(currency.id(), currency.starting());
            }
            data.setNew(false);
            data.markDirty();
        }
        cache.put(uuid, data);
        return data;
    }

    /** Blocking load for players that are already online when the plugin enables (/reload, plugman). */
    public PlayerData loadNow(Player player) {
        if (preload(player.getUniqueId(), player.getName())) return activate(player);
        return null;
    }

    /** Main thread, on quit: snapshot, drop from the cache and write asynchronously. */
    public void unload(Player player) {
        UUID uuid = player.getUniqueId();
        PlayerData data = cache.remove(uuid);
        if (data == null) return;
        lastQuit.put(uuid, sequence.incrementAndGet());
        queueSave(data);
    }

    public PlayerData get(UUID uuid) {
        return cache.get(uuid);
    }

    public PlayerData get(Player player) {
        return cache.get(player.getUniqueId());
    }

    public Iterable<PlayerData> loaded() {
        return cache.values();
    }

    // ---- saving ---------------------------------------------------------------------------------

    private void queueSave(PlayerData data) {
        PlayerSnapshot snapshot = data.snapshot();
        data.clearDirty();
        async(() -> {
            try {
                storage.save(snapshot);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not save data for " + snapshot.name() + " (" + snapshot.uuid() + ")", e);
                // Keep it dirty so the next autosave retries while the player is still online.
                data.markDirty();
            }
        });
    }

    /** Main thread. Queues a save for every profile changed since its last save. */
    public void saveDirty() {
        for (PlayerData data : cache.values()) {
            if (data.dirty()) queueSave(data);
        }
    }

    /** Main thread, plugin disable: flush everything and wait for the database thread to finish. */
    public void shutdown() {
        if (autosaveTask != null) autosaveTask.cancel();
        if (executor != null) {
            for (PlayerData data : cache.values()) queueSave(data);
            executor.shutdown();
            try {
                if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                    plugin.getLogger().severe("Timed out waiting for player data to save!");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        cache.clear();
        pending.clear();
        if (database != null) database.close();
    }

    // ---- offline access -------------------------------------------------------------------------

    /**
     * Applies a change to a player who may be offline (admin commands, reward commands...).
     *
     * <p>Offline edits are read-modify-write cycles against the database, so two of them for the
     * same player must never overlap or the second would overwrite the first. They are therefore
     * queued per player name and run strictly one after another.</p>
     *
     * @param action change to apply, always invoked on the main thread
     * @param done   invoked on the main thread with the affected profile, or null if the player is unknown
     */
    public void modify(String name, Consumer<PlayerData> action, Consumer<PlayerData> done) {
        String key = name.toLowerCase(Locale.ROOT);
        Deque<Runnable> queue = offlineEdits.get(key);
        if (queue == null) {
            Player online = Bukkit.getPlayerExact(name);
            PlayerData live = online == null ? null : get(online);
            if (live != null) {
                action.accept(live);
                done.accept(live);
                return;
            }
            queue = new ArrayDeque<>();
            offlineEdits.put(key, queue);
            queue.add(() -> modifyOffline(key, name, action, done));
            queue.peek().run();
        } else {
            // An edit for this player is already in flight: wait for it, whatever their online state is now.
            queue.add(() -> modifyOffline(key, name, action, done));
        }
    }

    /** Finishes the current offline edit of a player and starts the next queued one, if any. */
    private void nextOfflineEdit(String key) {
        Deque<Runnable> queue = offlineEdits.get(key);
        if (queue == null) return;
        queue.poll();
        Runnable next = queue.peek();
        if (next == null) offlineEdits.remove(key);
        else next.run();
    }

    private void modifyOffline(String key, String name, Consumer<PlayerData> action, Consumer<PlayerData> done) {
        boolean pause = pauseBoosters();
        async(() -> {
            PlayerData loaded;
            try {
                UUID uuid = storage.findUuid(name);
                loaded = uuid == null ? null : storage.load(uuid, null, pause);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not load offline data for " + name, e);
                loaded = null;
            }
            PlayerData offline = loaded;
            Bukkit.getScheduler().runTask(plugin, () -> {
                try {
                    if (offline == null || offline.isNew()) {
                        done.accept(null);
                        return;
                    }
                    // The player may have started logging in while we were reading: always prefer the
                    // object that is (or is about to become) live so the change is not overwritten.
                    PlayerData target = cache.get(offline.uuid());
                    Pending waiting = pending.get(offline.uuid());
                    if (target == null && waiting != null) target = waiting.data;
                    if (target != null) {
                        action.accept(target);
                        target.markDirty();
                        done.accept(target);
                        return;
                    }
                    action.accept(offline);
                    PlayerSnapshot snapshot = offline.snapshot();
                    // Queued before the next edit's load (same FIFO thread), so that load sees this write.
                    async(() -> {
                        try {
                            storage.save(snapshot);
                        } catch (SQLException e) {
                            plugin.getLogger().log(Level.SEVERE, "Could not save offline data for " + snapshot.name(), e);
                        }
                    });
                    done.accept(offline);
                } finally {
                    nextOfflineEdit(key);
                }
            });
        });
    }

    /** Read-only lookup of an online or offline profile; callback runs on the main thread (null if unknown). */
    public void lookup(String name, Consumer<PlayerData> callback) {
        Player online = Bukkit.getPlayerExact(name);
        PlayerData live = online == null ? null : get(online);
        if (live != null) {
            callback.accept(live);
            return;
        }
        boolean pause = pauseBoosters();
        async(() -> {
            PlayerData loaded = null;
            try {
                UUID uuid = storage.findUuid(name);
                if (uuid != null) loaded = storage.load(uuid, null, pause);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not load offline data for " + name, e);
            }
            PlayerData result = loaded == null || loaded.isNew() ? null : loaded;
            Bukkit.getScheduler().runTask(plugin, () -> callback.accept(result));
        });
    }
}
