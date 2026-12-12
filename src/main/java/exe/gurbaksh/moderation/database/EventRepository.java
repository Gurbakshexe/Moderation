package exe.gurbaksh.moderation.database;

import exe.gurbaksh.moderation.model.NetworkEvent;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class EventRepository {

    private final Database db;

    public EventRepository(Database db) {
        this.db = db;
    }

    public void insert(String type, String target, String data, String origin) throws SQLException {
        String sql = "INSERT INTO " + db.table("events") + " (type, target, data, origin, created) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, type);
            ps.setString(2, target);
            ps.setString(3, data);
            ps.setString(4, origin);
            ps.setLong(5, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    public long maxId() throws SQLException {
        try (Connection c = db.connection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(id), 0) FROM " + db.table("events"))) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    public List<NetworkEvent> since(long lastId) throws SQLException {
        String sql = "SELECT id, type, target, data, origin FROM " + db.table("events") + " WHERE id > ? ORDER BY id ASC LIMIT 500";
        List<NetworkEvent> out = new ArrayList<>();
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, lastId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new NetworkEvent(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5)));
                }
            }
        }
        return out;
    }

    public void purgeOlderThan(long timestamp) throws SQLException {
        try (Connection c = db.connection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM " + db.table("events") + " WHERE created < ?")) {
            ps.setLong(1, timestamp);
            ps.executeUpdate();
        }
    }
}
