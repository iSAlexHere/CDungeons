package es.celestial.celestialdungeons.storage;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.storage.data.Booster;
import es.celestial.celestialdungeons.storage.data.EdPlayer;
import es.celestial.celestialdungeons.util.Logger;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages storage and persistence of player data
 */
public class StorageManager {

    private final CelestialDungeons plugin;
    private final PlayerRepository repository;
    private Connection connection;

    public StorageManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.repository = new PlayerRepository();
    }

    /**
     * Initialize storage
     */
    public void initialize() {
        try {
            // Get connection from DatabaseManager
            connection = plugin.getDatabaseManager().getConnection();

            // Create additional tables if needed
            createTables();

            Logger.success("StorageManager initialized");
        } catch (Exception e) {
            Logger.error("Failed to initialize StorageManager");
            e.printStackTrace();
        }
    }

    /**
     * Create additional storage tables
     */
    private void createTables() throws SQLException {
        // Player stats table
        plugin.getDatabaseManager().executeUpdate(
            "CREATE TABLE IF NOT EXISTS player_stats (" +
            "uuid VARCHAR(36) PRIMARY KEY," +
            "total_kills INT DEFAULT 0," +
            "total_deaths INT DEFAULT 0," +
            "total_playtime BIGINT DEFAULT 0," +
            "first_join BIGINT," +
            "last_seen BIGINT" +
            ")"
        );

        Logger.debug("Storage tables created");
    }

    /**
     * Get player from cache
     * @return Player data or null if not loaded
     */
    public EdPlayer getPlayer(UUID uuid) {
        return repository.getPlayer(uuid);
    }

    /**
     * Load player from database
     */
    public EdPlayer loadPlayer(UUID uuid, String name) {
        EdPlayer player = repository.getPlayer(uuid);

        if (player != null) {
            return player;
        }

        // Load from database
        player = new EdPlayer(uuid, name);

        try {
            // Load player data
            ResultSet rs = plugin.getDatabaseManager().executeQuery(
                "SELECT * FROM player_data WHERE uuid = ?",
                uuid.toString()
            );

            if (rs.next()) {
                player.setName(rs.getString("name"));
                player.setLevel(rs.getInt("level"));
                player.setXp(rs.getDouble("xp"));
                player.setLastSeen(rs.getLong("last_seen"));
            }
            rs.close();

            // Load currencies
            rs = plugin.getDatabaseManager().executeQuery(
                "SELECT * FROM player_currency WHERE uuid = ?",
                uuid.toString()
            );

            while (rs.next()) {
                String currencyType = rs.getString("currency_type");
                double amount = rs.getDouble("amount");
                player.setCurrency(currencyType, amount);
            }
            rs.close();

            // Load enchantments
            rs = plugin.getDatabaseManager().executeQuery(
                "SELECT * FROM player_enchants WHERE uuid = ?",
                uuid.toString()
            );

            while (rs.next()) {
                String enchantId = rs.getString("enchant_id");
                int level = rs.getInt("level");
                player.setEnchantmentLevel(enchantId, level);
            }
            rs.close();

            // Load boosters
            rs = plugin.getDatabaseManager().executeQuery(
                "SELECT * FROM player_boosters WHERE uuid = ?",
                uuid.toString()
            );

            while (rs.next()) {
                String boosterType = rs.getString("booster_type");
                double multiplier = rs.getDouble("multiplier");
                long expireTime = rs.getLong("expire_time");
                long duration = (expireTime - System.currentTimeMillis()) / 1000;

                if (duration > 0) {
                    Booster booster = new Booster(boosterType, multiplier, duration);
                    player.addBooster(boosterType, booster);
                }
            }
            rs.close();

            // Load crystals
            rs = plugin.getDatabaseManager().executeQuery(
                "SELECT * FROM player_crystals WHERE uuid = ?",
                uuid.toString()
            );

            while (rs.next()) {
                String crystalType = rs.getString("crystal_type");
                int amount = rs.getInt("amount");
                player.setCrystalAmount(crystalType, amount);
            }
            rs.close();

            // Load stats
            rs = plugin.getDatabaseManager().executeQuery(
                "SELECT * FROM player_stats WHERE uuid = ?",
                uuid.toString()
            );

            if (rs.next()) {
                player.setTotalKills(rs.getInt("total_kills"));
                player.setTotalDeaths(rs.getInt("total_deaths"));
                player.setTotalPlaytime(rs.getLong("total_playtime"));
                player.setFirstJoin(rs.getLong("first_join"));
            }
            rs.close();

            Logger.debug("Loaded player data for " + name);

        } catch (SQLException e) {
            Logger.error("Failed to load player data for " + uuid);
            e.printStackTrace();
        }

        // Add to repository
        repository.addPlayer(player);

        return player;
    }

    /**
     * Save player to database
     */
    public void savePlayer(EdPlayer player) {
        try {
            // Save player data
            plugin.getDatabaseManager().executeUpdate(
                "MERGE INTO player_data (uuid, name, level, xp, last_seen) VALUES (?, ?, ?, ?, ?)",
                player.getUuid().toString(),
                player.getName(),
                player.getLevel(),
                player.getXp(),
                player.getLastSeen()
            );

            // Save currencies
            for (Map.Entry<String, Double> entry : player.getCurrencies().entrySet()) {
                plugin.getDatabaseManager().executeUpdate(
                    "MERGE INTO player_currency (uuid, currency_type, amount) VALUES (?, ?, ?)",
                    player.getUuid().toString(),
                    entry.getKey(),
                    entry.getValue()
                );
            }

            // Save enchantments
            for (Map.Entry<String, Integer> entry : player.getEnchantments().entrySet()) {
                plugin.getDatabaseManager().executeUpdate(
                    "MERGE INTO player_enchants (uuid, enchant_id, level) VALUES (?, ?, ?)",
                    player.getUuid().toString(),
                    entry.getKey(),
                    entry.getValue()
                );
            }

            // Save boosters
            for (Map.Entry<String, Booster> entry : player.getActiveBoosters().entrySet()) {
                Booster booster = entry.getValue();
                if (!booster.isExpired()) {
                    plugin.getDatabaseManager().executeUpdate(
                        "MERGE INTO player_boosters (uuid, booster_type, multiplier, expire_time) VALUES (?, ?, ?, ?)",
                        player.getUuid().toString(),
                        entry.getKey(),
                        booster.getMultiplier(),
                        booster.getExpireTime()
                    );
                }
            }

            // Save crystals
            for (Map.Entry<String, Integer> entry : player.getCrystals().entrySet()) {
                plugin.getDatabaseManager().executeUpdate(
                    "MERGE INTO player_crystals (uuid, crystal_type, amount) VALUES (?, ?, ?)",
                    player.getUuid().toString(),
                    entry.getKey(),
                    entry.getValue()
                );
            }

            // Save stats
            plugin.getDatabaseManager().executeUpdate(
                "MERGE INTO player_stats (uuid, total_kills, total_deaths, total_playtime, first_join, last_seen) VALUES (?, ?, ?, ?, ?, ?)",
                player.getUuid().toString(),
                player.getTotalKills(),
                player.getTotalDeaths(),
                player.getTotalPlaytime(),
                player.getFirstJoin(),
                player.getLastSeen()
            );

            Logger.debug("Saved player data for " + player.getName());

        } catch (SQLException e) {
            Logger.error("Failed to save player data for " + player.getName());
            e.printStackTrace();
        }
    }

    /**
     * Save all players (alias for saveAll)
     */
    public void saveAllPlayers() {
        saveAll();
    }

    /**
     * Save all players
     */
    public void saveAll() {
        Logger.debug("Saving all player data...");

        for (EdPlayer player : repository.getAllPlayers()) {
            savePlayer(player);
        }

        Logger.debug("All player data saved");
    }

    /**
     * Get player repository
     */
    public PlayerRepository getRepository() {
        return repository;
    }

    /**
     * Unload player (save and remove from cache)
     */
    public void unloadPlayer(UUID uuid) {
        EdPlayer player = repository.getPlayer(uuid);

        if (player != null) {
            savePlayer(player);
            repository.removePlayer(uuid);
            Logger.debug("Unloaded player " + player.getName());
        }
    }
}
