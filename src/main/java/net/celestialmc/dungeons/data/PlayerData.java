package net.celestialmc.dungeons.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.celestialmc.dungeons.booster.Booster;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * In-memory profile of one player. Loaded on the database thread, then owned by the main thread:
 * every mutation must happen on the server thread. Mutators flag the profile dirty so the periodic
 * save only writes profiles that actually changed.
 */
public final class PlayerData {

    private final UUID uuid;
    private String name;
    private final Map<String, Double> balances = new HashMap<>();
    private final Map<String, Integer> enchants = new HashMap<>();
    private final Map<String, Long> zoneKills = new HashMap<>();
    private final Map<String, Integer> bossProgress = new HashMap<>();
    private final Set<String> unlockedZones = new HashSet<>();
    private final List<Booster> boosters = new ArrayList<>();
    private int level = 1;
    private double xp;
    private int rebirths;
    private double rebirthPoints;
    private long kills;
    private long bossKills;
    private String lastZone;
    private boolean autoRebirth;
    private boolean newPlayer;
    private volatile boolean dirty;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name == null ? "" : name;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.equals(this.name)) {
            this.name = name;
            dirty = true;
        }
    }

    // ---- currencies -------------------------------------------------------------------------

    public double balance(String currency) {
        return balances.getOrDefault(currency, 0.0);
    }

    public Map<String, Double> balances() {
        return balances;
    }

    public void setBalance(String currency, double amount) {
        if (Double.isNaN(amount)) return;
        balances.put(currency, Math.max(0, Math.min(Double.MAX_VALUE, amount)));
        dirty = true;
    }

    public void add(String currency, double amount) {
        if (amount > 0) setBalance(currency, balance(currency) + amount);
    }

    /** Removes the amount only if the player can afford it. */
    public boolean take(String currency, double amount) {
        if (amount <= 0) return true;
        double current = balance(currency);
        if (current < amount) return false;
        setBalance(currency, current - amount);
        return true;
    }

    // ---- progression ------------------------------------------------------------------------

    public int level() {
        return level;
    }

    public void setLevel(int level) {
        this.level = Math.max(1, level);
        dirty = true;
    }

    public double xp() {
        return xp;
    }

    public void setXp(double xp) {
        this.xp = Double.isNaN(xp) ? 0 : Math.max(0, xp);
        dirty = true;
    }

    public int rebirths() {
        return rebirths;
    }

    public void setRebirths(int rebirths) {
        this.rebirths = Math.max(0, rebirths);
        dirty = true;
    }

    public double rebirthPoints() {
        return rebirthPoints;
    }

    public void setRebirthPoints(double points) {
        this.rebirthPoints = Double.isNaN(points) ? 0 : Math.max(0, points);
        dirty = true;
    }

    public long kills() {
        return kills;
    }

    public long bossKills() {
        return bossKills;
    }

    /** Used when loading from storage. */
    public void restoreKills(long kills, long bossKills) {
        this.kills = kills;
        this.bossKills = bossKills;
    }

    public void addKill(String zone, boolean boss) {
        kills++;
        if (boss) bossKills++;
        zoneKills.merge(zone, 1L, Long::sum);
        dirty = true;
    }

    public long zoneKills(String zone) {
        return zoneKills.getOrDefault(zone, 0L);
    }

    /** Kills in the zone since its boss last spawned. */
    public int bossProgress(String zone) {
        return bossProgress.getOrDefault(zone, 0);
    }

    public void setBossProgress(String zone, int progress) {
        bossProgress.put(zone, Math.max(0, progress));
        dirty = true;
    }

    // ---- enchants ---------------------------------------------------------------------------

    public int enchantLevel(String id) {
        return enchants.getOrDefault(id, 0);
    }

    public void setEnchantLevel(String id, int level) {
        enchants.put(id, Math.max(0, level));
        dirty = true;
    }

    public Map<String, Integer> enchants() {
        return enchants;
    }

    // ---- zones ------------------------------------------------------------------------------

    public Set<String> unlockedZones() {
        return unlockedZones;
    }

    public void unlockZone(String id) {
        if (unlockedZones.add(id)) dirty = true;
    }

    public String lastZone() {
        return lastZone;
    }

    public void setLastZone(String zone) {
        if (zone == null ? lastZone != null : !zone.equals(lastZone)) {
            lastZone = zone;
            dirty = true;
        }
    }

    // ---- misc -------------------------------------------------------------------------------

    public boolean autoRebirth() {
        return autoRebirth;
    }

    public void setAutoRebirth(boolean autoRebirth) {
        this.autoRebirth = autoRebirth;
        dirty = true;
    }

    /** Personal boosters. Call {@link #markDirty()} after changing the list. */
    public List<Booster> boosters() {
        return boosters;
    }

    public boolean isNew() {
        return newPlayer;
    }

    public void setNew(boolean newPlayer) {
        this.newPlayer = newPlayer;
    }

    public boolean dirty() {
        return dirty;
    }

    public void markDirty() {
        dirty = true;
    }

    public void clearDirty() {
        dirty = false;
    }

    // ---- persistence ------------------------------------------------------------------------

    /** Must be called on the main thread. */
    public PlayerSnapshot snapshot() {
        return new PlayerSnapshot(uuid, name, level, xp, rebirths, rebirthPoints, kills, bossKills,
                Map.copyOf(balances), Map.copyOf(enchants), extraJson());
    }

    /** Everything that never needs to be queried or sorted in SQL is stored as one JSON column. */
    private String extraJson() {
        JsonObject root = new JsonObject();
        JsonObject zk = new JsonObject();
        zoneKills.forEach(zk::addProperty);
        root.add("zoneKills", zk);
        JsonObject bp = new JsonObject();
        bossProgress.forEach(bp::addProperty);
        root.add("bossProgress", bp);
        JsonArray unlocked = new JsonArray();
        unlockedZones.forEach(unlocked::add);
        root.add("unlocked", unlocked);
        if (lastZone != null) root.addProperty("lastZone", lastZone);
        root.addProperty("autoRebirth", autoRebirth);
        JsonArray boosterArray = new JsonArray();
        long now = System.currentTimeMillis();
        for (Booster booster : boosters) {
            if (booster.expired()) continue;
            JsonObject json = new JsonObject();
            json.addProperty("id", booster.id());
            json.addProperty("target", booster.target());
            json.addProperty("multiplier", booster.multiplier());
            json.addProperty("expiresAt", booster.expiresAt());
            // Both forms are stored so "pause while offline" can be toggled without losing boosters.
            json.addProperty("remaining", booster.expiresAt() - now);
            json.addProperty("source", booster.source());
            boosterArray.add(json);
        }
        root.add("boosters", boosterArray);
        return root.toString();
    }

    /**
     * @param pauseOffline when true, personal boosters resume with the time they had left at save time
     */
    public void readExtra(String json, boolean pauseOffline) {
        if (json == null || json.isBlank()) return;
        JsonObject root;
        try {
            root = JsonParser.parseString(json).getAsJsonObject();
        } catch (RuntimeException e) {
            return; // corrupt blob: keep the SQL columns, drop the extras
        }
        if (root.has("zoneKills")) {
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("zoneKills").entrySet()) {
                zoneKills.put(entry.getKey(), entry.getValue().getAsLong());
            }
        }
        if (root.has("bossProgress")) {
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("bossProgress").entrySet()) {
                bossProgress.put(entry.getKey(), entry.getValue().getAsInt());
            }
        }
        if (root.has("unlocked")) {
            for (JsonElement element : root.getAsJsonArray("unlocked")) unlockedZones.add(element.getAsString());
        }
        if (root.has("lastZone")) lastZone = root.get("lastZone").getAsString();
        if (root.has("autoRebirth")) autoRebirth = root.get("autoRebirth").getAsBoolean();
        if (root.has("boosters")) {
            long now = System.currentTimeMillis();
            for (JsonElement element : root.getAsJsonArray("boosters")) {
                JsonObject b = element.getAsJsonObject();
                long expiresAt = pauseOffline ? now + b.get("remaining").getAsLong() : b.get("expiresAt").getAsLong();
                if (expiresAt <= now) continue;
                boosters.add(new Booster(b.get("id").getAsString(), b.get("target").getAsString(),
                        b.get("multiplier").getAsDouble(), expiresAt, b.has("source") ? b.get("source").getAsString() : ""));
            }
        }
    }
}
