package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.model.Zone;
import es.celestial.celestialdungeons.model.Zone.ZoneStage;
import es.celestial.celestialdungeons.model.ZoneSession;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Manager for dungeon zones
 */
public class ZoneManager {

    private final CelestialDungeons plugin;
    private final Map<String, Zone> zones;
    private final Map<UUID, ZoneSession> activeSessions;
    private final Map<UUID, ZoneSession> playerSessions;

    public ZoneManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.zones = new HashMap<>();
        this.activeSessions = new HashMap<>();
        this.playerSessions = new HashMap<>();
    }

    /**
     * Load zones
     */
    public void load() {
        zones.clear();

        FileConfiguration config = plugin.getConfigManager().getZonesConfig();
        ConfigurationSection zonesSection = config.getConfigurationSection("zones");

        if (zonesSection != null) {
            for (String key : zonesSection.getKeys(false)) {
                Zone zone = loadZone(key, zonesSection.getConfigurationSection(key));
                if (zone != null) {
                    zones.put(key, zone);
                    Logger.debug("Loaded zone: " + key);
                }
            }
        }

        Logger.debug("ZoneManager loaded (" + zones.size() + " zones)");
    }

    /**
     * Load a single zone
     */
    private Zone loadZone(String id, ConfigurationSection section) {
        if (section == null) {
            return null;
        }

        Zone zone = new Zone(id);
        zone.setDisplayName(section.getString("display-name", id));
        zone.setDescription(section.getString("description", ""));
        zone.setMaxPlayers(section.getInt("max-players", 10));
        zone.setEnabled(section.getBoolean("enabled", true));

        // Load spawn location
        if (section.contains("spawn-location")) {
            zone.setSpawnLocation(deserializeLocation(section.getConfigurationSection("spawn-location")));
        }

        // Load stages
        ConfigurationSection stagesSection = section.getConfigurationSection("stages");
        if (stagesSection != null) {
            for (String stageKey : stagesSection.getKeys(false)) {
                int stageNumber = Integer.parseInt(stageKey);
                ConfigurationSection stageSection = stagesSection.getConfigurationSection(stageKey);

                if (stageSection != null) {
                    ZoneStage stage = new ZoneStage(stageNumber);
                    stage.setMobIds(stageSection.getStringList("mobs"));
                    stage.setMobCount(stageSection.getInt("mob-count", 1));

                    if (stageSection.contains("spawn-location")) {
                        stage.setSpawnLocation(deserializeLocation(stageSection.getConfigurationSection("spawn-location")));
                    }

                    zone.addStage(stage);
                }
            }
        }

        return zone;
    }

    /**
     * Reload zones
     */
    public void reload() {
        load();
        Logger.debug("ZoneManager reloaded");
    }

    /**
     * Get zone by ID
     */
    public Zone getZone(String id) {
        return zones.get(id);
    }

    /**
     * Get all zones
     */
    public Collection<Zone> getAllZones() {
        return zones.values();
    }

    /**
     * Register a zone
     */
    public void registerZone(Zone zone) {
        zones.put(zone.getId(), zone);
        Logger.debug("Registered zone: " + zone.getId());
    }

    /**
     * Join a zone
     */
    public boolean joinZone(Player player, String zoneId) {
        UUID playerId = player.getUniqueId();

        // Check if already in zone
        if (playerSessions.containsKey(playerId)) {
            MessageUtil.send(player, "zones.already-in-zone");
            return false;
        }

        // Get zone
        Zone zone = getZone(zoneId);
        if (zone == null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("zone", zoneId);
            MessageUtil.send(player, "zones.zone-not-found", placeholders);
            return false;
        }

        // Check if zone is enabled
        if (!zone.isEnabled()) {
            MessageUtil.send(player, "zones.zone-not-found");
            return false;
        }

        // Find or create session
        ZoneSession session = findAvailableSession(zone);
        if (session == null) {
            session = createSession(zone);
        }

        // Add player to session
        session.addPlayer(playerId);
        playerSessions.put(playerId, session);

        // Teleport player
        if (zone.getSpawnLocation() != null) {
            player.teleport(zone.getSpawnLocation());
        }

        // Success message
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("zone", zone.getDisplayName());
        MessageUtil.send(player, "zones.join-success", placeholders);

        // Show title notification
        plugin.getTitleManager().showZoneJoin(player, zone.getDisplayName());

        Logger.debug(player.getName() + " joined zone " + zoneId);
        return true;
    }

    /**
     * Leave current zone
     */
    public boolean leaveZone(Player player) {
        UUID playerId = player.getUniqueId();

        if (!playerSessions.containsKey(playerId)) {
            MessageUtil.send(player, "zones.not-in-zone");
            return false;
        }

        ZoneSession session = playerSessions.get(playerId);
        session.removePlayer(playerId);
        playerSessions.remove(playerId);

        // Remove session if empty
        if (session.isEmpty()) {
            activeSessions.remove(session.getSessionId());
            Logger.debug("Removed empty session: " + session.getSessionId());
        }

        MessageUtil.send(player, "zones.leave-success");

        // Show title notification
        plugin.getTitleManager().showZoneLeave(player);

        Logger.debug(player.getName() + " left zone");
        return true;
    }

    /**
     * Get player's current zone session
     */
    public ZoneSession getPlayerSession(UUID playerId) {
        return playerSessions.get(playerId);
    }

    /**
     * Check if player is in a zone
     */
    public boolean isInZone(UUID playerId) {
        return playerSessions.containsKey(playerId);
    }

    /**
     * Find available session for a zone
     */
    private ZoneSession findAvailableSession(Zone zone) {
        for (ZoneSession session : activeSessions.values()) {
            if (session.getZone().getId().equals(zone.getId()) &&
                session.getPlayerCount() < zone.getMaxPlayers() &&
                session.isActive()) {
                return session;
            }
        }
        return null;
    }

    /**
     * Create a new session for a zone
     */
    private ZoneSession createSession(Zone zone) {
        ZoneSession session = new ZoneSession(zone);
        activeSessions.put(session.getSessionId(), session);
        Logger.debug("Created new session for zone: " + zone.getId());
        return session;
    }

    /**
     * Get session by ID
     */
    public ZoneSession getSession(UUID sessionId) {
        return activeSessions.get(sessionId);
    }

    /**
     * Get all active sessions
     */
    public Collection<ZoneSession> getActiveSessions() {
        return activeSessions.values();
    }

    /**
     * Complete current stage and move to next
     */
    public void completeStage(ZoneSession session) {
        int currentStage = session.getCurrentStage();

        // Notify players
        for (UUID playerId : session.getPlayers()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                Map<String, String> placeholders = new HashMap<>();
                placeholders.put("stage", String.valueOf(currentStage + 1));
                MessageUtil.send(player, "zones.stage-complete", placeholders);

                // Show title notification
                plugin.getTitleManager().showStageComplete(player, currentStage + 1);
            }
        }

        // Check if zone is complete
        if (!session.hasNextStage()) {
            completeZone(session);
        } else {
            session.nextStage();
            startStage(session);
        }
    }

    /**
     * Start a stage
     */
    private void startStage(ZoneSession session) {
        int stageIndex = session.getCurrentStage();
        Zone zone = session.getZone();

        if (stageIndex >= zone.getStages().size()) {
            return;
        }

        ZoneStage stage = zone.getStages().get(stageIndex);

        // Spawn mobs via MobManager
        if (plugin.getMobManager() != null) {
            plugin.getMobManager().spawnStageMobs(session, stage);
        }

        Logger.debug("Started stage " + (stageIndex + 1) + " for session " + session.getSessionId());
    }

    /**
     * Complete a zone
     */
    private void completeZone(ZoneSession session) {
        // Notify players
        for (UUID playerId : session.getPlayers()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                MessageUtil.send(player, "zones.zone-complete");

                // Show title notification
                plugin.getTitleManager().showZoneComplete(player, session.getZone().getDisplayName());

                // Give rewards
                giveRewards(player, session.getZone());
            }
        }

        // End session
        session.setActive(false);
        activeSessions.remove(session.getSessionId());

        Logger.debug("Zone completed: " + session.getZone().getId());
    }

    /**
     * Give rewards to player
     */
    private void giveRewards(Player player, Zone zone) {
        // TODO: Implement reward system
        Logger.debug("Giving rewards to " + player.getName() + " for completing " + zone.getId());
    }

    /**
     * Deserialize location from config
     */
    private Location deserializeLocation(ConfigurationSection section) {
        if (section == null) {
            return null;
        }

        String worldName = section.getString("world");
        if (worldName == null || Bukkit.getWorld(worldName) == null) {
            return null;
        }

        return new Location(
            Bukkit.getWorld(worldName),
            section.getDouble("x"),
            section.getDouble("y"),
            section.getDouble("z"),
            (float) section.getDouble("yaw", 0),
            (float) section.getDouble("pitch", 0)
        );
    }

    /**
     * Shutdown manager
     */
    public void shutdown() {
        // Kick all players from zones
        for (UUID playerId : new HashSet<>(playerSessions.keySet())) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                leaveZone(player);
            }
        }

        activeSessions.clear();
        playerSessions.clear();

        Logger.debug("ZoneManager shutdown");
    }
}
