package es.celestial.celestialdungeons.database;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Database manager for CelestialDungeons
 * Handles H2 database connections and operations
 */
public class DatabaseManager {

    private final CelestialDungeons plugin;
    private Connection connection;
    private final String databaseType;
    private final Map<UUID, PlayerData> playerDataCache;

    public DatabaseManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.playerDataCache = new HashMap<>();

        FileConfiguration config = plugin.getConfigManager().getMainConfig();
        this.databaseType = config.getString("database.method", "h2");
    }

    /**
     * Initialize database connection and create tables
     */
    public void initialize() throws SQLException {
        // Connect to database
        connect();

        // Create tables
        createTables();

        Logger.success("Database initialized successfully");
    }

    /**
     * Connect to the database
     */
    private void connect() throws SQLException {
        FileConfiguration config = plugin.getConfigManager().getMainConfig();

        if (databaseType.equalsIgnoreCase("h2")) {
            // Load H2 driver explicitly (required for Paper 1.21+ with Java 21)
            // Note: H2 is relocated by maven-shade-plugin to avoid conflicts
            try {
                Class.forName("es.celestial.celestialdungeons.libs.h2.Driver");
            } catch (ClassNotFoundException e) {
                throw new SQLException("H2 driver not found in classpath. Make sure H2 is included in the plugin JAR.", e);
            }

            // H2 Database
            String fileName = config.getString("database.h2.file", "celestialDungeons_data");
            File dbFile = new File(plugin.getDataFolder(), fileName);
            String url = "jdbc:h2:" + dbFile.getAbsolutePath() + ";AUTO_SERVER=TRUE";

            connection = DriverManager.getConnection(url, "sa", "");
            Logger.debug("Connected to H2 database: " + dbFile.getAbsolutePath());

        } else if (databaseType.equalsIgnoreCase("mysql")) {
            // MySQL Database
            String host = config.getString("database.mysql.host", "localhost");
            int port = config.getInt("database.mysql.port", 3306);
            String database = config.getString("database.mysql.database", "CelestialDungeons");
            String username = config.getString("database.mysql.username", "root");
            String password = config.getString("database.mysql.password", "password");

            String url = "jdbc:mysql://" + host + ":" + port + "/" + database + "?autoReconnect=true&useSSL=false";
            connection = DriverManager.getConnection(url, username, password);
            Logger.debug("Connected to MySQL database: " + host + ":" + port + "/" + database);

        } else {
            throw new SQLException("Unsupported database type: " + databaseType);
        }
    }

    /**
     * Create database tables
     */
    private void createTables() throws SQLException {
        // Player data table
        executeUpdate(
            "CREATE TABLE IF NOT EXISTS player_data (" +
            "uuid VARCHAR(36) PRIMARY KEY," +
            "name VARCHAR(16) NOT NULL," +
            "level INT DEFAULT 1," +
            "xp DOUBLE DEFAULT 0," +
            "last_seen BIGINT DEFAULT 0" +
            ")"
        );

        // Currency table
        executeUpdate(
            "CREATE TABLE IF NOT EXISTS player_currency (" +
            "uuid VARCHAR(36)," +
            "currency_type VARCHAR(32)," +
            "amount DOUBLE DEFAULT 0," +
            "PRIMARY KEY (uuid, currency_type)" +
            ")"
        );

        // Zone sessions table
        executeUpdate(
            "CREATE TABLE IF NOT EXISTS zone_sessions (" +
            "id INT AUTO_INCREMENT PRIMARY KEY," +
            "uuid VARCHAR(36)," +
            "zone_id VARCHAR(64)," +
            "start_time BIGINT," +
            "end_time BIGINT," +
            "completed BOOLEAN DEFAULT FALSE" +
            ")"
        );

        // Enchantments table
        executeUpdate(
            "CREATE TABLE IF NOT EXISTS player_enchants (" +
            "uuid VARCHAR(36)," +
            "enchant_id VARCHAR(64)," +
            "level INT DEFAULT 1," +
            "PRIMARY KEY (uuid, enchant_id)" +
            ")"
        );

        // Boosters table
        executeUpdate(
            "CREATE TABLE IF NOT EXISTS player_boosters (" +
            "uuid VARCHAR(36)," +
            "booster_type VARCHAR(32)," +
            "multiplier DOUBLE," +
            "expire_time BIGINT," +
            "PRIMARY KEY (uuid, booster_type)" +
            ")"
        );

        // Crystals table
        executeUpdate(
            "CREATE TABLE IF NOT EXISTS player_crystals (" +
            "uuid VARCHAR(36)," +
            "crystal_type VARCHAR(32)," +
            "amount INT DEFAULT 0," +
            "PRIMARY KEY (uuid, crystal_type)" +
            ")"
        );

        Logger.debug("Database tables created");
    }

    /**
     * Execute an update query
     */
    public void executeUpdate(String sql) throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate(sql);
        }
    }

    /**
     * Execute a prepared update
     */
    public void executeUpdate(String sql, Object... params) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            stmt.executeUpdate();
        }
    }

    /**
     * Execute a query
     */
    public ResultSet executeQuery(String sql) throws SQLException {
        Statement stmt = connection.createStatement();
        return stmt.executeQuery(sql);
    }

    /**
     * Execute a prepared query
     */
    public ResultSet executeQuery(String sql, Object... params) throws SQLException {
        PreparedStatement stmt = connection.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            stmt.setObject(i + 1, params[i]);
        }
        return stmt.executeQuery();
    }

    /**
     * Load player data
     */
    public PlayerData loadPlayerData(UUID uuid) {
        if (playerDataCache.containsKey(uuid)) {
            return playerDataCache.get(uuid);
        }

        try {
            ResultSet rs = executeQuery(
                "SELECT * FROM player_data WHERE uuid = ?",
                uuid.toString()
            );

            PlayerData data;
            if (rs.next()) {
                data = new PlayerData(
                    uuid,
                    rs.getString("name"),
                    rs.getInt("level"),
                    rs.getDouble("xp"),
                    rs.getLong("last_seen")
                );
            } else {
                // Create new player data
                data = new PlayerData(uuid, "Unknown", 1, 0, System.currentTimeMillis());
                savePlayerData(data);
            }

            playerDataCache.put(uuid, data);
            rs.close();
            return data;

        } catch (SQLException e) {
            Logger.error("Failed to load player data for " + uuid);
            e.printStackTrace();
            return new PlayerData(uuid, "Unknown", 1, 0, System.currentTimeMillis());
        }
    }

    /**
     * Save player data
     */
    public void savePlayerData(PlayerData data) {
        try {
            executeUpdate(
                "MERGE INTO player_data (uuid, name, level, xp, last_seen) VALUES (?, ?, ?, ?, ?)",
                data.getUuid().toString(),
                data.getName(),
                data.getLevel(),
                data.getXp(),
                data.getLastSeen()
            );
            Logger.debug("Saved player data for " + data.getName());
        } catch (SQLException e) {
            Logger.error("Failed to save player data for " + data.getName());
            e.printStackTrace();
        }
    }

    /**
     * Load player currency
     */
    public double loadCurrency(UUID uuid, String currencyType) {
        try {
            ResultSet rs = executeQuery(
                "SELECT amount FROM player_currency WHERE uuid = ? AND currency_type = ?",
                uuid.toString(),
                currencyType
            );

            if (rs.next()) {
                double amount = rs.getDouble("amount");
                rs.close();
                return amount;
            }
            rs.close();
            return 0;

        } catch (SQLException e) {
            Logger.error("Failed to load currency " + currencyType + " for " + uuid);
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * Save player currency
     */
    public void saveCurrency(UUID uuid, String currencyType, double amount) {
        try {
            executeUpdate(
                "MERGE INTO player_currency (uuid, currency_type, amount) VALUES (?, ?, ?)",
                uuid.toString(),
                currencyType,
                amount
            );
            Logger.debug("Saved currency " + currencyType + " for " + uuid);
        } catch (SQLException e) {
            Logger.error("Failed to save currency " + currencyType + " for " + uuid);
            e.printStackTrace();
        }
    }

    /**
     * Save all cached data
     */
    public void saveAll() {
        Logger.debug("Saving all cached player data...");

        for (PlayerData data : playerDataCache.values()) {
            savePlayerData(data);
        }

        Logger.debug("All player data saved");
    }

    /**
     * Get player data cache
     */
    public Map<UUID, PlayerData> getPlayerDataCache() {
        return playerDataCache;
    }

    /**
     * Get database connection
     */
    public Connection getConnection() {
        return connection;
    }

    /**
     * Close database connection
     */
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                Logger.debug("Database connection closed");
            }
        } catch (SQLException e) {
            Logger.error("Failed to close database connection");
            e.printStackTrace();
        }
    }

    /**
     * Player data class
     */
    public static class PlayerData {
        private final UUID uuid;
        private String name;
        private int level;
        private double xp;
        private long lastSeen;

        public PlayerData(UUID uuid, String name, int level, double xp, long lastSeen) {
            this.uuid = uuid;
            this.name = name;
            this.level = level;
            this.xp = xp;
            this.lastSeen = lastSeen;
        }

        public UUID getUuid() {
            return uuid;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getLevel() {
            return level;
        }

        public void setLevel(int level) {
            this.level = level;
        }

        public double getXp() {
            return xp;
        }

        public void setXp(double xp) {
            this.xp = xp;
        }

        public long getLastSeen() {
            return lastSeen;
        }

        public void setLastSeen(long lastSeen) {
            this.lastSeen = lastSeen;
        }
    }
}
