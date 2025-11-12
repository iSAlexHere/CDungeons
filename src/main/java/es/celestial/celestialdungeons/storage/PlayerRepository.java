package es.celestial.celestialdungeons.storage;

import es.celestial.celestialdungeons.storage.data.EdPlayer;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Repository for player data
 */
public class PlayerRepository {

    private final Map<UUID, EdPlayer> players;

    public PlayerRepository() {
        this.players = new HashMap<>();
    }

    /**
     * Get player by UUID
     */
    public EdPlayer getPlayer(UUID uuid) {
        return players.get(uuid);
    }

    /**
     * Get player by UUID, create if doesn't exist
     */
    public EdPlayer getOrCreatePlayer(UUID uuid, String name) {
        return players.computeIfAbsent(uuid, id -> new EdPlayer(id, name));
    }

    /**
     * Add or update player
     */
    public void addPlayer(EdPlayer player) {
        players.put(player.getUuid(), player);
    }

    /**
     * Remove player from cache
     */
    public void removePlayer(UUID uuid) {
        players.remove(uuid);
    }

    /**
     * Check if player exists in cache
     */
    public boolean hasPlayer(UUID uuid) {
        return players.containsKey(uuid);
    }

    /**
     * Get all players
     */
    public Collection<EdPlayer> getAllPlayers() {
        return players.values();
    }

    /**
     * Get all player UUIDs
     */
    public Collection<UUID> getAllPlayerUUIDs() {
        return players.keySet();
    }

    /**
     * Clear all players
     */
    public void clear() {
        players.clear();
    }

    /**
     * Get player count
     */
    public int getPlayerCount() {
        return players.size();
    }
}
