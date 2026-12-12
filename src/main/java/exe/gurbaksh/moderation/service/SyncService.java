package exe.gurbaksh.moderation.service;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.model.NetworkEvent;
import exe.gurbaksh.moderation.text.Text;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Keeps every instance (proxy + all backend servers) in sync through the shared database:
 * kicks, mute changes and staff notifications are written as events that every other
 * instance polls and applies locally.
 */
public final class SyncService {

    private static final long KEEP_MILLIS = TimeUnit.MINUTES.toMillis(5);

    private final ModerationCore core;
    private volatile long lastId;
    private int polls;

    public SyncService(ModerationCore core) {
        this.core = core;
    }

    public void start() throws SQLException {
        lastId = core.events().maxId();
        int interval = Math.max(1, core.config().integer("sync.poll-interval-seconds", 2));
        core.scheduler().scheduleWithFixedDelay(this::poll, interval, interval, TimeUnit.SECONDS);
    }

    /** Publishes an event to the other instances and applies it here immediately. */
    public void publish(String type, String target, String data) throws SQLException {
        core.events().insert(type, target, data, core.instanceId());
        handle(type, target, data);
    }

    private void poll() {
        try {
            List<NetworkEvent> events = core.events().since(lastId);
            for (NetworkEvent e : events) {
                lastId = Math.max(lastId, e.id());
                if (core.instanceId().equals(e.origin())) {
                    continue; // already handled when published
                }
                try {
                    handle(e.type(), e.target(), e.data());
                } catch (Exception ex) {
                    core.logger().warn("Failed to handle event {}: {}", e.type(), ex.getMessage());
                }
            }
            if (++polls % 60 == 0) {
                core.events().purgeOlderThan(System.currentTimeMillis() - KEEP_MILLIS);
            }
        } catch (Exception ex) {
            core.logger().debug("Event poll failed: {}", ex.getMessage());
        }
    }

    private void handle(String type, String target, String data) throws SQLException {
        switch (type) {
            case NetworkEvent.KICK -> core.platform().kick(UUID.fromString(target), Text.component(data));
            case NetworkEvent.KICK_IP -> core.platform().kickByIp(target, Text.component(data));
            case NetworkEvent.MUTE -> {
                UUID uuid = UUID.fromString(target);
                if (core.platform().enforcesChat() && core.platform().isOnline(uuid)) {
                    core.muteCache().load(uuid);
                }
            }
            case NetworkEvent.BROADCAST -> core.platform().broadcast("moderation.notify", Text.component(data));
            default -> {
                // unknown event from a newer version: ignore
            }
        }
    }
}
