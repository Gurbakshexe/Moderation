package exe.gurbaksh.moderation.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import exe.gurbaksh.moderation.config.YamlConfig;
import org.mariadb.jdbc.MariaDbDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Connection pool + schema. Works with the MySQL/MariaDB databases created in Pterodactyl. */
public final class Database implements AutoCloseable {

    private final HikariDataSource source;
    private final String prefix;

    public Database(YamlConfig cfg) throws SQLException {
        String host = cfg.string("database.host", "127.0.0.1");
        int port = cfg.integer("database.port", 3306);
        String name = cfg.string("database.name", "moderation");
        boolean ssl = cfg.bool("database.ssl", false);

        // table prefix is interpolated into SQL, so keep it strictly alphanumeric
        this.prefix = cfg.string("database.table-prefix", "moderation_").replaceAll("[^A-Za-z0-9_]", "");

        MariaDbDataSource ds = new MariaDbDataSource();
        ds.setUrl("jdbc:mariadb://" + host + ":" + port + "/" + name
                + "?sslMode=" + (ssl ? "trust" : "disable") + "&connectTimeout=10000");
        ds.setUser(cfg.string("database.username", "moderation"));
        ds.setPassword(cfg.string("database.password", ""));

        HikariConfig hc = new HikariConfig();
        hc.setDataSource(ds);
        hc.setPoolName("Moderation-Pool");
        hc.setMaximumPoolSize(Math.max(2, cfg.integer("database.pool.max-size", 6)));
        hc.setMinimumIdle(Math.max(1, cfg.integer("database.pool.min-idle", 1)));
        hc.setMaxLifetime(cfg.integer("database.pool.max-lifetime-seconds", 1800) * 1000L);
        hc.setConnectionTimeout(cfg.integer("database.pool.connection-timeout-seconds", 10) * 1000L);
        this.source = new HikariDataSource(hc);
    }

    public Connection connection() throws SQLException {
        return source.getConnection();
    }

    public String table(String name) {
        return prefix + name;
    }

    public void createTables() throws SQLException {
        try (Connection c = connection(); Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("players") + " ("
                    + "uuid VARCHAR(36) NOT NULL PRIMARY KEY,"
                    + "name VARCHAR(32) NOT NULL,"
                    + "name_lower VARCHAR(32) NOT NULL,"
                    + "ip VARCHAR(64),"
                    + "first_seen BIGINT NOT NULL,"
                    + "last_seen BIGINT NOT NULL,"
                    + "INDEX idx_name (name_lower),"
                    + "INDEX idx_ip (ip)"
                    + ") DEFAULT CHARSET=utf8mb4");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("punishments") + " ("
                    + "id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,"
                    + "type VARCHAR(16) NOT NULL,"
                    + "target_uuid VARCHAR(36),"
                    + "target_name VARCHAR(32),"
                    + "target_ip VARCHAR(64),"
                    + "reason TEXT NOT NULL,"
                    + "staff_name VARCHAR(32) NOT NULL,"
                    + "staff_uuid VARCHAR(36),"
                    + "created BIGINT NOT NULL,"
                    + "expires BIGINT NOT NULL DEFAULT 0,"
                    + "active TINYINT(1) NOT NULL DEFAULT 1,"
                    + "removed_by VARCHAR(32),"
                    + "removed_at BIGINT NOT NULL DEFAULT 0,"
                    + "server VARCHAR(64),"
                    + "INDEX idx_target (target_uuid, type, active),"
                    + "INDEX idx_ip (target_ip, type, active)"
                    + ") DEFAULT CHARSET=utf8mb4");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("events") + " ("
                    + "id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,"
                    + "type VARCHAR(16) NOT NULL,"
                    + "target VARCHAR(64),"
                    + "data TEXT,"
                    + "origin VARCHAR(40),"
                    + "created BIGINT NOT NULL"
                    + ") DEFAULT CHARSET=utf8mb4");
        }
    }

    @Override
    public void close() {
        source.close();
    }
}
