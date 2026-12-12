package exe.gurbaksh.moderation.database;

import exe.gurbaksh.moderation.model.Punishment;
import exe.gurbaksh.moderation.model.PunishmentType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class PunishmentRepository {

    private static final String COLUMNS = "id, type, target_uuid, target_name, target_ip, reason, staff_name, "
            + "staff_uuid, created, expires, active, removed_by, removed_at, server";

    private final Database db;

    public PunishmentRepository(Database db) {
        this.db = db;
    }

    private String table() {
        return db.table("punishments");
    }

    public long insert(Punishment p) throws SQLException {
        String sql = "INSERT INTO " + table() + " (type, target_uuid, target_name, target_ip, reason, staff_name, "
                + "staff_uuid, created, expires, active, removed_by, removed_at, server) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, 0, ?)";
        try (Connection c = db.connection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.type().name());
            setNullable(ps, 2, p.targetUuid());
            setNullable(ps, 3, p.targetName());
            setNullable(ps, 4, p.targetIp());
            ps.setString(5, p.reason());
            ps.setString(6, p.staffName());
            setNullable(ps, 7, p.staffUuid());
            ps.setLong(8, p.created());
            ps.setLong(9, p.expires());
            ps.setBoolean(10, p.active());
            setNullable(ps, 11, p.server());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : 0L;
            }
        }
    }

    public Optional<Punishment> findActive(PunishmentType type, String uuid) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM " + table() + " WHERE type = ? AND target_uuid = ? AND active = 1 "
                + "AND (expires = 0 OR expires > ?) ORDER BY id DESC LIMIT 1";
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, type.name());
            ps.setString(2, uuid);
            ps.setLong(3, System.currentTimeMillis());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Punishment> findActiveByIp(PunishmentType type, String ip) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM " + table() + " WHERE type = ? AND target_ip = ? AND active = 1 "
                + "AND (expires = 0 OR expires > ?) ORDER BY id DESC LIMIT 1";
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, type.name());
            ps.setString(2, ip);
            ps.setLong(3, System.currentTimeMillis());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Deactivates every active punishment of the type for the player. Returns the number changed. */
    public int deactivate(PunishmentType type, String uuid, String by, long now) throws SQLException {
        String sql = "UPDATE " + table() + " SET active = 0, removed_by = ?, removed_at = ? "
                + "WHERE type = ? AND target_uuid = ? AND active = 1 AND (expires = 0 OR expires > ?)";
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, by);
            ps.setLong(2, now);
            ps.setString(3, type.name());
            ps.setString(4, uuid);
            ps.setLong(5, now);
            return ps.executeUpdate();
        }
    }

    /** Deactivates every active IP ban on the address. Returns the number changed. */
    public int deactivateIp(PunishmentType type, String ip, String by, long now) throws SQLException {
        String sql = "UPDATE " + table() + " SET active = 0, removed_by = ?, removed_at = ? "
                + "WHERE type = ? AND target_ip = ? AND active = 1 AND (expires = 0 OR expires > ?)";
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, by);
            ps.setLong(2, now);
            ps.setString(3, type.name());
            ps.setString(4, ip);
            ps.setLong(5, now);
            return ps.executeUpdate();
        }
    }

    public List<Punishment> history(String uuid, int limit) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM " + table() + " WHERE target_uuid = ? ORDER BY id DESC LIMIT ?";
        List<Punishment> out = new ArrayList<>();
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, uuid);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(map(rs));
                }
            }
        }
        return out;
    }

    public Map<PunishmentType, Integer> counts(String uuid) throws SQLException {
        String sql = "SELECT type, COUNT(*) FROM " + table() + " WHERE target_uuid = ? GROUP BY type";
        Map<PunishmentType, Integer> out = new EnumMap<>(PunishmentType.class);
        try (Connection c = db.connection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, uuid);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try {
                        out.put(PunishmentType.valueOf(rs.getString(1)), rs.getInt(2));
                    } catch (IllegalArgumentException ignored) {
                        // unknown type written by a newer version
                    }
                }
            }
        }
        return out;
    }

    private static void setNullable(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private static Punishment map(ResultSet rs) throws SQLException {
        return new Punishment(
                rs.getLong("id"),
                PunishmentType.valueOf(rs.getString("type")),
                rs.getString("target_uuid"),
                rs.getString("target_name"),
                rs.getString("target_ip"),
                rs.getString("reason"),
                rs.getString("staff_name"),
                rs.getString("staff_uuid"),
                rs.getLong("created"),
                rs.getLong("expires"),
                rs.getBoolean("active"),
                rs.getString("removed_by"),
                rs.getLong("removed_at"),
                rs.getString("server"));
    }
}
