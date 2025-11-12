package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Manager for player boosters
 */
public class BoosterManager {

    private final CelestialDungeons plugin;
    private final Map<UUID, Map<BoosterType, Booster>> activeBoosters;

    public BoosterManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.activeBoosters = new HashMap<>();
        startBoosterCheckTask();
    }

    /**
     * Load boosters
     */
    public void load() {
        Logger.debug("BoosterManager loaded");
    }

    /**
     * Reload boosters
     */
    public void reload() {
        Logger.debug("BoosterManager reloaded");
    }

    /**
     * Activate a booster for a player
     */
    public void activateBooster(UUID playerId, BoosterType type, double multiplier, long durationSeconds) {
        if (!activeBoosters.containsKey(playerId)) {
            activeBoosters.put(playerId, new HashMap<>());
        }

        Map<BoosterType, Booster> playerBoosters = activeBoosters.get(playerId);

        // Check if already active
        if (playerBoosters.containsKey(type)) {
            boolean allowStacking = plugin.getConfigManager().getMainConfig()
                .getBoolean("boosters.allow-stacking", false);

            if (!allowStacking) {
                Player player = Bukkit.getPlayer(playerId);
                if (player != null) {
                    MessageUtil.send(player, "boosters.already-active");
                }
                return;
            }
        }

        // Create and activate booster
        Booster booster = new Booster(type, multiplier, durationSeconds);
        playerBoosters.put(type, booster);

        // Notify player
        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("booster", type.getDisplayName());
            placeholders.put("duration", MessageUtil.formatDuration(durationSeconds));
            MessageUtil.send(player, "boosters.activated", placeholders);
        }

        Logger.debug("Activated " + type + " booster for " + playerId + " (" + multiplier + "x, " + durationSeconds + "s)");
    }

    /**
     * Remove a booster from a player
     */
    public void removeBooster(UUID playerId, BoosterType type) {
        if (!activeBoosters.containsKey(playerId)) {
            return;
        }

        activeBoosters.get(playerId).remove(type);

        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("booster", type.getDisplayName());
            MessageUtil.send(player, "boosters.expired", placeholders);
        }
    }

    /**
     * Get XP multiplier for player
     */
    public double getXPMultiplier(UUID playerId) {
        return getMultiplier(playerId, BoosterType.XP);
    }

    /**
     * Get damage multiplier for player
     */
    public double getDamageMultiplier(UUID playerId) {
        return getMultiplier(playerId, BoosterType.DAMAGE);
    }

    /**
     * Get currency multiplier for player
     */
    public double getCurrencyMultiplier(UUID playerId) {
        return getMultiplier(playerId, BoosterType.CURRENCY);
    }

    /**
     * Get drop rate multiplier for player
     */
    public double getDropRateMultiplier(UUID playerId) {
        return getMultiplier(playerId, BoosterType.DROP_RATE);
    }

    /**
     * Get multiplier for a specific booster type
     */
    private double getMultiplier(UUID playerId, BoosterType type) {
        if (!activeBoosters.containsKey(playerId)) {
            return 1.0;
        }

        Booster booster = activeBoosters.get(playerId).get(type);
        if (booster == null || booster.isExpired()) {
            return 1.0;
        }

        return booster.getMultiplier();
    }

    /**
     * Get all active boosters for a player
     */
    public Map<BoosterType, Booster> getActiveBoosters(UUID playerId) {
        if (!activeBoosters.containsKey(playerId)) {
            return new HashMap<>();
        }
        return new HashMap<>(activeBoosters.get(playerId));
    }

    /**
     * Check if player has a booster active
     */
    public boolean hasBooster(UUID playerId, BoosterType type) {
        if (!activeBoosters.containsKey(playerId)) {
            return false;
        }

        Booster booster = activeBoosters.get(playerId).get(type);
        return booster != null && !booster.isExpired();
    }

    /**
     * Start booster check task
     */
    private void startBoosterCheckTask() {
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            for (UUID playerId : new HashSet<>(activeBoosters.keySet())) {
                Map<BoosterType, Booster> playerBoosters = activeBoosters.get(playerId);

                for (BoosterType type : new HashSet<>(playerBoosters.keySet())) {
                    Booster booster = playerBoosters.get(type);

                    if (booster.isExpired()) {
                        removeBooster(playerId, type);
                    }
                }

                // Remove player if no boosters
                if (playerBoosters.isEmpty()) {
                    activeBoosters.remove(playerId);
                }
            }
        }, 20L, 20L); // Every second

        Logger.debug("Booster check task started");
    }

    /**
     * Clear player boosters
     */
    public void clearBoosters(UUID playerId) {
        activeBoosters.remove(playerId);
    }

    /**
     * Booster class
     */
    public static class Booster {
        private final BoosterType type;
        private final double multiplier;
        private final long expireTime;

        public Booster(BoosterType type, double multiplier, long durationSeconds) {
            this.type = type;
            this.multiplier = multiplier;
            this.expireTime = System.currentTimeMillis() + (durationSeconds * 1000);
        }

        public BoosterType getType() {
            return type;
        }

        public double getMultiplier() {
            return multiplier;
        }

        public long getExpireTime() {
            return expireTime;
        }

        public long getTimeLeft() {
            return Math.max(0, (expireTime - System.currentTimeMillis()) / 1000);
        }

        public boolean isExpired() {
            return System.currentTimeMillis() >= expireTime;
        }
    }

    /**
     * Booster types
     */
    public enum BoosterType {
        XP("XP Booster"),
        DAMAGE("Damage Booster"),
        CURRENCY("Currency Booster"),
        DROP_RATE("Drop Rate Booster");

        private final String displayName;

        BoosterType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
