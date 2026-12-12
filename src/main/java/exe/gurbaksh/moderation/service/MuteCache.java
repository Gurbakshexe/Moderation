package exe.gurbaksh.moderation.service;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.model.Punishment;
import exe.gurbaksh.moderation.model.PunishmentType;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Active mutes of players connected to this instance. Chat handlers read only this
 * map, so no database call ever happens on a game or region thread.
 */
public final class MuteCache {

    private final ModerationCore core;
    private final ConcurrentMap<UUID, Punishment> mutes = new ConcurrentHashMap<>();

    public MuteCache(ModerationCore core) {
        this.core = core;
    }

    /** Reloads the player's mute from the database (call from an async thread). */
    public void load(UUID uuid) throws SQLException {
        Optional<Punishment> mute = core.punishments().findActive(PunishmentType.MUTE, uuid.toString());
        if (mute.isPresent()) {
            mutes.put(uuid, mute.get());
        } else {
            mutes.remove(uuid);
        }
    }

    /** Returns the active mute or null. Expired mutes are dropped. */
    public Punishment get(UUID uuid) {
        Punishment p = mutes.get(uuid);
        if (p == null) {
            return null;
        }
        if (!p.activeNow(System.currentTimeMillis())) {
            mutes.remove(uuid, p);
            return null;
        }
        return p;
    }

    public void remove(UUID uuid) {
        mutes.remove(uuid);
    }
}
