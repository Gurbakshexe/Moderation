package exe.gurbaksh.moderation.model;

import java.util.UUID;

public record PlayerRecord(UUID uuid, String name, String ip, long firstSeen, long lastSeen) {
}
