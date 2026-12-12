package exe.gurbaksh.moderation.service;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.config.Messages;
import exe.gurbaksh.moderation.model.NetworkEvent;
import exe.gurbaksh.moderation.model.PlayerRecord;
import exe.gurbaksh.moderation.model.Punishment;
import exe.gurbaksh.moderation.model.PunishmentType;
import exe.gurbaksh.moderation.platform.Actor;

import java.sql.SQLException;
import java.util.Map;

/**
 * Creates and revokes punishments, then fans the result out (kick, sync, staff broadcast, webhook).
 * Once the database write succeeded the punishment exists: a failing fan-out step is logged but
 * never reported to the staff member as a failed punishment.
 */
public final class PunishmentService {

    private final ModerationCore core;

    public PunishmentService(ModerationCore core) {
        this.core = core;
    }

    /**
     * @param action     command name (ban, tempban, banip, kick, mute, tempmute) - selects messages and embed
     * @param durationMs 0 for permanent
     */
    public Punishment punish(String action, PunishmentType type, PlayerRecord target, String reason,
                             Actor staff, long durationMs) throws SQLException {
        long now = System.currentTimeMillis();
        long expires = durationMs > 0 ? now + durationMs : 0;
        String ip = type == PunishmentType.IPBAN ? target.ip() : null;

        Punishment p = new Punishment(0, type, target.uuid().toString(), target.name(), ip, reason,
                staff.name(), staff.uuid() == null ? null : staff.uuid().toString(), now, expires,
                type != PunishmentType.KICK, null, 0, core.serverName());
        p = p.withId(core.punishments().insert(p));

        Map<String, String> vars = core.messages().vars(p);
        vars.put("uuid", target.uuid().toString());

        try {
            switch (type) {
                case BAN -> core.sync().publish(NetworkEvent.KICK, target.uuid().toString(),
                        core.messages().formatLines("screens.ban", vars));
                case IPBAN -> core.sync().publish(NetworkEvent.KICK_IP, ip,
                        core.messages().formatLines("screens.ip-ban", vars));
                case KICK -> core.sync().publish(NetworkEvent.KICK, target.uuid().toString(),
                        core.messages().formatLines("screens.kick", vars));
                case MUTE -> core.sync().publish(NetworkEvent.MUTE, target.uuid().toString(), "");
            }
        } catch (SQLException e) {
            core.logger().error("Punishment #{} was saved but could not be synced to other servers: {}", p.id(), e.getMessage());
        }

        announce(action, vars);
        return p;
    }

    /** Removes the active punishment. Returns false when nothing was active. */
    public boolean revoke(String action, PunishmentType type, PlayerRecord target, Actor staff) throws SQLException {
        long now = System.currentTimeMillis();
        int changed = type == PunishmentType.IPBAN
                ? core.punishments().deactivateIp(type, target.ip(), staff.name(), now)
                : core.punishments().deactivate(type, target.uuid().toString(), staff.name(), now);
        if (changed == 0) {
            return false;
        }
        if (type == PunishmentType.MUTE) {
            try {
                core.sync().publish(NetworkEvent.MUTE, target.uuid().toString(), "");
            } catch (SQLException e) {
                core.logger().error("Unmute of {} was saved but could not be synced: {}", target.name(), e.getMessage());
            }
        }
        announce(action, Messages.vars(
                "player", target.name(),
                "staff", staff.name(),
                "uuid", target.uuid().toString(),
                "server", core.serverName()));
        return true;
    }

    private void announce(String action, Map<String, String> vars) {
        try {
            if (core.config().bool("broadcast.enabled", true) && core.messages().has("broadcast." + action)) {
                core.sync().publish(NetworkEvent.BROADCAST, null, core.messages().format("broadcast." + action, vars));
            }
        } catch (SQLException e) {
            core.logger().warn("Could not broadcast the {} notification: {}", action, e.getMessage());
        }
        try {
            core.webhook().send(action, vars);
        } catch (RuntimeException e) {
            core.logger().warn("Webhook failed for {}: {}", action, e.getMessage());
        }
    }
}
