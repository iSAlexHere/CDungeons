package net.celestialmc.dungeons.data;

import net.celestialmc.dungeons.booster.Booster;
import net.celestialmc.dungeons.leaderboard.TopEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** All SQL lives here. Every method blocks and must only be called from the database thread. */
public final class PlayerStorage {

    private final Database db;

    public PlayerStorage(Database db) {
        this.db = db;
    }

    /**
     * @param name current name, or null to keep the stored one (offline lookups)
     * @return the stored profile, or a fresh one flagged {@link PlayerData#isNew()}
     */
    public PlayerData load(UUID uuid, String name, boolean pauseBoostersOffline) throws SQLException {
        String id = uuid.toString();
        try (Connection connection = db.connection()) {
            PlayerData data;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT name, level, xp, rebirths, rebirth_points, kills, boss_kills, extra FROM " + db.table("players") + " WHERE uuid = ?")) {
                statement.setString(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        data = new PlayerData(uuid, name);
                        data.setNew(true);
                        data.clearDirty();
                        return data;
                    }
                    data = new PlayerData(uuid, name != null ? name : rs.getString("name"));
                    data.setLevel(rs.getInt("level"));
                    data.setXp(rs.getDouble("xp"));
                    data.setRebirths(rs.getInt("rebirths"));
                    data.setRebirthPoints(rs.getDouble("rebirth_points"));
                    data.restoreKills(rs.getLong("kills"), rs.getLong("boss_kills"));
                    data.readExtra(rs.getString("extra"), pauseBoostersOffline);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT currency, amount FROM " + db.table("balances") + " WHERE uuid = ?")) {
                statement.setString(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) data.setBalance(rs.getString(1), rs.getDouble(2));
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT enchant, level FROM " + db.table("enchants") + " WHERE uuid = ?")) {
                statement.setString(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) data.setEnchantLevel(rs.getString(1), rs.getInt(2));
                }
            }
            data.clearDirty();
            return data;
        }
    }

    /** Writes the whole profile in one transaction so a crash can never leave it half-saved. */
    public void save(PlayerSnapshot snapshot) throws SQLException {
        String id = snapshot.uuid().toString();
        try (Connection connection = db.connection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                // REPLACE INTO is understood by both SQLite and MySQL, which keeps a single code path.
                try (PreparedStatement statement = connection.prepareStatement("REPLACE INTO " + db.table("players")
                        + " (uuid, name, level, xp, rebirths, rebirth_points, kills, boss_kills, extra, last_seen) VALUES (?,?,?,?,?,?,?,?,?,?)")) {
                    statement.setString(1, id);
                    statement.setString(2, snapshot.name());
                    statement.setInt(3, snapshot.level());
                    statement.setDouble(4, snapshot.xp());
                    statement.setInt(5, snapshot.rebirths());
                    statement.setDouble(6, snapshot.rebirthPoints());
                    statement.setLong(7, snapshot.kills());
                    statement.setLong(8, snapshot.bossKills());
                    statement.setString(9, snapshot.extra());
                    statement.setLong(10, System.currentTimeMillis());
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "REPLACE INTO " + db.table("balances") + " (uuid, currency, amount) VALUES (?,?,?)")) {
                    for (Map.Entry<String, Double> entry : snapshot.balances().entrySet()) {
                        statement.setString(1, id);
                        statement.setString(2, entry.getKey());
                        statement.setDouble(3, entry.getValue());
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "REPLACE INTO " + db.table("enchants") + " (uuid, enchant, level) VALUES (?,?,?)")) {
                    for (Map.Entry<String, Integer> entry : snapshot.enchants().entrySet()) {
                        statement.setString(1, id);
                        statement.setString(2, entry.getKey());
                        statement.setInt(3, entry.getValue());
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        }
    }

    public UUID findUuid(String name) throws SQLException {
        try (Connection connection = db.connection(); PreparedStatement statement = connection.prepareStatement(
                "SELECT uuid FROM " + db.table("players") + " WHERE LOWER(name) = LOWER(?) ORDER BY last_seen DESC LIMIT 1")) {
            statement.setString(1, name);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? UUID.fromString(rs.getString(1)) : null;
            }
        }
    }

    /**
     * @param column   a column of the players table, or null to rank by a currency
     * @param currency the currency id when column is null
     */
    public List<TopEntry> top(String column, String currency, int limit) throws SQLException {
        String sql;
        if (column != null) {
            // column comes from a fixed whitelist in LeaderboardManager, never from user input
            sql = "SELECT uuid, name, " + column + " AS v FROM " + db.table("players") + " ORDER BY " + column + " DESC"
                    + (column.equals("level") ? ", xp DESC" : "") + " LIMIT ?";
        } else {
            sql = "SELECT p.uuid, p.name, b.amount AS v FROM " + db.table("balances") + " b JOIN " + db.table("players")
                    + " p ON p.uuid = b.uuid WHERE b.currency = ? ORDER BY b.amount DESC LIMIT ?";
        }
        List<TopEntry> entries = new ArrayList<>();
        try (Connection connection = db.connection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            int index = 1;
            if (column == null) statement.setString(index++, currency);
            statement.setInt(index, limit);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) entries.add(new TopEntry(UUID.fromString(rs.getString(1)), rs.getString(2), rs.getDouble(3)));
            }
        }
        return entries;
    }

    public List<Booster> loadGlobalBoosters() throws SQLException {
        List<Booster> boosters = new ArrayList<>();
        try (Connection connection = db.connection(); PreparedStatement statement = connection.prepareStatement(
                "SELECT id, target, multiplier, expires_at, source FROM " + db.table("boosters"));
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                Booster booster = new Booster(rs.getString(1), rs.getString(2), rs.getDouble(3), rs.getLong(4), rs.getString(5));
                if (!booster.expired()) boosters.add(booster);
            }
        }
        return boosters;
    }

    public void saveGlobalBoosters(List<Booster> boosters) throws SQLException {
        try (Connection connection = db.connection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement("DELETE FROM " + db.table("boosters"))) {
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement("INSERT INTO " + db.table("boosters")
                        + " (id, target, multiplier, expires_at, source) VALUES (?,?,?,?,?)")) {
                    for (Booster booster : boosters) {
                        statement.setString(1, booster.id());
                        statement.setString(2, booster.target());
                        statement.setDouble(3, booster.multiplier());
                        statement.setLong(4, booster.expiresAt());
                        statement.setString(5, booster.source());
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        }
    }
}
