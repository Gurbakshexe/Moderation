package exe.gurbaksh.moderation.model;

/**
 * One row of the punishments table. {@code expires == 0} means permanent.
 */
public record Punishment(
        long id,
        PunishmentType type,
        String targetUuid,
        String targetName,
        String targetIp,
        String reason,
        String staffName,
        String staffUuid,
        long created,
        long expires,
        boolean active,
        String removedBy,
        long removedAt,
        String server
) {

    public boolean permanent() {
        return expires == 0;
    }

    public boolean expired(long now) {
        return expires != 0 && expires <= now;
    }

    /** Active flag set AND not yet expired. */
    public boolean activeNow(long now) {
        return active && !expired(now);
    }

    public Punishment withId(long newId) {
        return new Punishment(newId, type, targetUuid, targetName, targetIp, reason, staffName, staffUuid,
                created, expires, active, removedBy, removedAt, server);
    }
}
