package net.celestialmc.dungeons.data;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import net.celestialmc.dungeons.CelestialDungeons;
import org.bukkit.configuration.ConfigurationSection;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Connection pool + schema. SQLite (file in the plugin folder) by default, MySQL/MariaDB optional.
 * Both JDBC drivers ship with Paper, so only HikariCP is shaded into the jar.
 */
public final class Database {

    private final CelestialDungeons plugin;
    private HikariDataSource dataSource;
    private boolean mysql;
    private String prefix = "cd_";

    public Database(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    public void connect() throws SQLException {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("storage");
        String type = section == null ? "sqlite" : section.getString("type", "sqlite");
        mysql = type.equalsIgnoreCase("mysql") || type.equalsIgnoreCase("mariadb");
        String configuredPrefix = section == null ? "cd_" : section.getString("table-prefix", "cd_");
        // The prefix is concatenated into SQL, so only allow a safe identifier.
        prefix = configuredPrefix != null && configuredPrefix.matches("[A-Za-z0-9_]{0,16}") ? configuredPrefix : "cd_";

        HikariConfig config = new HikariConfig();
        config.setPoolName("CelestialDungeons");
        if (mysql) {
            ConfigurationSection my = section.getConfigurationSection("mysql");
            if (my == null) throw new SQLException("storage.mysql section is missing in config.yml");
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
            config.setJdbcUrl("jdbc:mysql://" + my.getString("host", "localhost") + ":" + my.getInt("port", 3306) + "/"
                    + my.getString("database", "dungeons") + my.getString("properties", "?useSSL=false&characterEncoding=utf8"));
            config.setUsername(my.getString("username", "root"));
            config.setPassword(my.getString("password", ""));
            config.setMaximumPoolSize(Math.max(1, my.getInt("pool-size", 4)));
            config.setMaxLifetime(1_700_000L);
        } else {
            File file = new File(plugin.getDataFolder(), section == null ? "data.db" : section.getString("sqlite-file", "data.db"));
            config.setDriverClassName("org.sqlite.JDBC");
            config.setJdbcUrl("jdbc:sqlite:" + file.getAbsolutePath());
            // SQLite allows a single writer; one connection avoids SQLITE_BUSY entirely.
            config.setMaximumPoolSize(1);
        }
        config.setConnectionTimeout(10_000L);
        try {
            dataSource = new HikariDataSource(config);
        } catch (RuntimeException e) {
            throw new SQLException("Could not open the " + (mysql ? "MySQL" : "SQLite") + " database: " + e.getMessage(), e);
        }
        createTables();
    }

    private void createTables() throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + prefix + "players ("
                    + "uuid VARCHAR(36) NOT NULL PRIMARY KEY, name VARCHAR(32) NOT NULL, level INT NOT NULL, xp DOUBLE NOT NULL, "
                    + "rebirths INT NOT NULL, rebirth_points DOUBLE NOT NULL, kills BIGINT NOT NULL, boss_kills BIGINT NOT NULL, "
                    + "extra TEXT, last_seen BIGINT NOT NULL)");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + prefix + "balances ("
                    + "uuid VARCHAR(36) NOT NULL, currency VARCHAR(32) NOT NULL, amount DOUBLE NOT NULL, PRIMARY KEY (uuid, currency)"
                    + (mysql ? ", KEY " + prefix + "bal_top (currency, amount)" : "") + ")");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + prefix + "enchants ("
                    + "uuid VARCHAR(36) NOT NULL, enchant VARCHAR(48) NOT NULL, level INT NOT NULL, PRIMARY KEY (uuid, enchant))");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + prefix + "boosters ("
                    + "id VARCHAR(36) NOT NULL PRIMARY KEY, target VARCHAR(32) NOT NULL, multiplier DOUBLE NOT NULL, "
                    + "expires_at BIGINT NOT NULL, source VARCHAR(64))");
            if (!mysql) {
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS " + prefix + "bal_top ON " + prefix + "balances (currency, amount)");
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS " + prefix + "players_name ON " + prefix + "players (name)");
            }
        }
    }

    public Connection connection() throws SQLException {
        if (dataSource == null) throw new SQLException("database is closed");
        return dataSource.getConnection();
    }

    public String table(String name) {
        return prefix + name;
    }

    public boolean isMysql() {
        return mysql;
    }

    public void close() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }
}
