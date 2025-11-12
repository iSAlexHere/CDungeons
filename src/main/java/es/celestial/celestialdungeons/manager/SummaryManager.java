package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Manager for session summaries and statistics
 */
public class SummaryManager {

    private final CelestialDungeons plugin;
    private final Map<UUID, SessionSummary> sessionSummaries;

    public SummaryManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.sessionSummaries = new HashMap<>();
    }

    /**
     * Load summary data
     */
    public void load() {
        Logger.debug("SummaryManager loaded");
    }

    /**
     * Reload summary data
     */
    public void reload() {
        Logger.debug("SummaryManager reloaded");
    }

    /**
     * Start session summary for a player
     */
    public void startSummary(UUID playerId, String zoneName) {
        SessionSummary summary = new SessionSummary(zoneName);
        sessionSummaries.put(playerId, summary);
    }

    /**
     * Get session summary for a player
     */
    public SessionSummary getSummary(UUID playerId) {
        return sessionSummaries.getOrDefault(playerId, null);
    }

    /**
     * Add mob kill to summary
     */
    public void addMobKill(UUID playerId, String mobName) {
        SessionSummary summary = getSummary(playerId);
        if (summary != null) {
            summary.addMobKill(mobName);
        }
    }

    /**
     * Add damage dealt to summary
     */
    public void addDamageDealt(UUID playerId, double damage) {
        SessionSummary summary = getSummary(playerId);
        if (summary != null) {
            summary.addDamageDealt(damage);
        }
    }

    /**
     * Add XP gained to summary
     */
    public void addXPGained(UUID playerId, double xp) {
        SessionSummary summary = getSummary(playerId);
        if (summary != null) {
            summary.addXPGained(xp);
        }
    }

    /**
     * Show summary to player
     */
    public void showSummary(Player player) {
        UUID playerId = player.getUniqueId();
        SessionSummary summary = getSummary(playerId);

        if (summary == null) {
            return;
        }

        // Send summary messages
        player.sendMessage(MessageUtil.colorize("&6&m          &r &e&lSession Summary &6&m          "));
        player.sendMessage(MessageUtil.colorize("&eZone: &f" + summary.getZoneName()));
        player.sendMessage(MessageUtil.colorize("&eDuration: &f" + MessageUtil.formatDuration(summary.getDuration() / 1000)));
        player.sendMessage(MessageUtil.colorize("&eMobs Killed: &f" + summary.getTotalMobKills()));
        player.sendMessage(MessageUtil.colorize("&eDamage Dealt: &f" + MessageUtil.formatNumber(summary.getTotalDamage())));
        player.sendMessage(MessageUtil.colorize("&eXP Gained: &f" + MessageUtil.formatNumber(summary.getTotalXP())));
        player.sendMessage(MessageUtil.colorize("&6&m                                    "));
    }

    /**
     * End session summary
     */
    public void endSummary(UUID playerId) {
        sessionSummaries.remove(playerId);
    }

    /**
     * Session summary class
     */
    public static class SessionSummary {
        private final String zoneName;
        private final long startTime;
        private final Map<String, Integer> mobKills;
        private double totalDamage;
        private double totalXP;

        public SessionSummary(String zoneName) {
            this.zoneName = zoneName;
            this.startTime = System.currentTimeMillis();
            this.mobKills = new HashMap<>();
            this.totalDamage = 0;
            this.totalXP = 0;
        }

        public String getZoneName() {
            return zoneName;
        }

        public long getStartTime() {
            return startTime;
        }

        public long getDuration() {
            return System.currentTimeMillis() - startTime;
        }

        public void addMobKill(String mobName) {
            mobKills.put(mobName, mobKills.getOrDefault(mobName, 0) + 1);
        }

        public int getTotalMobKills() {
            return mobKills.values().stream().mapToInt(Integer::intValue).sum();
        }

        public void addDamageDealt(double damage) {
            this.totalDamage += damage;
        }

        public double getTotalDamage() {
            return totalDamage;
        }

        public void addXPGained(double xp) {
            this.totalXP += xp;
        }

        public double getTotalXP() {
            return totalXP;
        }

        public Map<String, Integer> getMobKills() {
            return mobKills;
        }
    }
}
