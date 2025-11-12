package es.celestial.celestialdungeons.model;

import org.bukkit.entity.Player;

import java.util.*;

/**
 * Represents an active zone session
 */
public class ZoneSession {

    private final UUID sessionId;
    private final Zone zone;
    private final Set<UUID> players;
    private final Map<UUID, MobInstance> activeMobs;
    private int currentStage;
    private long startTime;
    private boolean active;

    public ZoneSession(Zone zone) {
        this.sessionId = UUID.randomUUID();
        this.zone = zone;
        this.players = new HashSet<>();
        this.activeMobs = new HashMap<>();
        this.currentStage = 0;
        this.startTime = System.currentTimeMillis();
        this.active = true;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public Zone getZone() {
        return zone;
    }

    public Set<UUID> getPlayers() {
        return players;
    }

    public void addPlayer(UUID playerId) {
        players.add(playerId);
    }

    public void removePlayer(UUID playerId) {
        players.remove(playerId);
    }

    public boolean hasPlayer(UUID playerId) {
        return players.contains(playerId);
    }

    public Map<UUID, MobInstance> getActiveMobs() {
        return activeMobs;
    }

    public void addMob(MobInstance mob) {
        activeMobs.put(mob.getEntityId(), mob);
    }

    public void removeMob(UUID entityId) {
        activeMobs.remove(entityId);
    }

    public MobInstance getMob(UUID entityId) {
        return activeMobs.get(entityId);
    }

    public int getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(int currentStage) {
        this.currentStage = currentStage;
    }

    public void nextStage() {
        this.currentStage++;
    }

    public boolean hasNextStage() {
        return currentStage < zone.getStages().size() - 1;
    }

    public long getStartTime() {
        return startTime;
    }

    public long getDuration() {
        return System.currentTimeMillis() - startTime;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isEmpty() {
        return players.isEmpty();
    }

    public int getPlayerCount() {
        return players.size();
    }
}
