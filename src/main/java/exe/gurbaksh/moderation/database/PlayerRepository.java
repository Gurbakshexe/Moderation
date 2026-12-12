package exe.gurbaksh.moderation.database;

import exe.gurbaksh.moderation.model.PlayerRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class PlayerRepository {

    private final Database db;

    public PlayerRepository(Database db) {
        this.db = db;
    }

    public void upsert(UUID uuid, String name, String ip, long now) throws SQLException {
        String sql = "INSERT INTO " + db.table("players") + " (uuid, name, name_lower, ip, first_seen, last_seen) "
                + "VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                + "name = VALUES(name), name_lower = VALUES(name_lower), ip = COALESCE(VALUES(ip), ip), last_seen = VALUES(last_seen)";
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, name);
            ps.setString(3, name.toLowerCase());
            ps.setString(4, ip);
            ps.setLong(5, now);
            ps.setLong(6, now);
            ps.executeUpdate();
        }
    }

    public Optional<PlayerRecord> findByName(String name) throws SQLException {
        String sql = "SELECT uuid, name, ip, first_seen, last_seen FROM " + db.table("players")
                + " WHERE name_lower = ? ORDER BY last_seen DESC LIMIT 1";
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public List<String> recentNames(int limit) throws SQLException {
        String sql = "SELECT name FROM " + db.table("players") + " ORDER BY last_seen DESC LIMIT ?";
        List<String> names = new ArrayList<>();
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    names.add(rs.getString(1));
                }
            }
        }
        return names;
    }

    private static PlayerRecord map(ResultSet rs) throws SQLException {
        return new PlayerRecord(UUID.fromString(rs.getString("uuid")), rs.getString("name"), rs.getString("ip"),
                rs.getLong("first_seen"), rs.getLong("last_seen"));
    }
}
