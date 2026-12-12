package exe.gurbaksh.moderation.database;

import exe.gurbaksh.moderation.model.NetworkEvent;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Event timestamps come from the database clock, so servers with slightly different
 * system clocks still agree on which events are recent.
 */
public final class EventRepository {

    private static final String NOW_MS = "CAST(UNIX_TIMESTAMP(NOW(3)) * 1000 AS UNSIGNED)";

    private final Database db;

    public EventRepository(Database db) {
        this.db = db;
    }

    public void insert(String type, String target, String data, String origin) throws SQLException {
        String sql = "INSERT INTO " + db.table("events") + " (type, target, data, origin, created) VALUES (?, ?, ?, ?, "
                + NOW_MS + ")";
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, type);
            ps.setString(2, target);
            ps.setString(3, data);
            ps.setString(4, origin);
            ps.executeUpdate();
        }
    }

    /** Events created within the last {@code windowMillis}, oldest first. */
    public List<NetworkEvent> recent(long windowMillis) throws SQLException {
        String sql = "SELECT id, type, target, data, origin FROM " + db.table("events")
                + " WHERE created >= " + NOW_MS + " - ? ORDER BY id ASC LIMIT 1000";
        List<NetworkEvent> out = new ArrayList<>();
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, windowMillis);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new NetworkEvent(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5)));
                }
            }
        }
        return out;
    }

    /** Deletes events older than {@code keepMillis}. */
    public void purge(long keepMillis) throws SQLException {
        String sql = "DELETE FROM " + db.table("events") + " WHERE created < " + NOW_MS + " - ?";
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, keepMillis);
            ps.executeUpdate();
        }
    }
}
