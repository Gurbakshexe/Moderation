package exe.gurbaksh.moderation.service;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.model.Punishment;
import exe.gurbaksh.moderation.model.PunishmentType;
import exe.gurbaksh.moderation.util.IpUtil;
import net.kyori.adventure.text.Component;

import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Login-time logic shared by the Paper/Folia and Velocity listeners. Must run off the main thread. */
public final class LoginService {

    private final ModerationCore core;

    public LoginService(ModerationCore core) {
        this.core = core;
    }

    /**
     * Records the player and checks for bans.
     *
     * @return the ban screen to show, or empty when the player may join
     */
    public Optional<Component> handleLogin(UUID uuid, String name, String rawIp) {
        String ip = IpUtil.usable(rawIp, core.config().bool("settings.ignore-private-ips", true));
        try {
            core.players().upsert(uuid, name, ip, System.currentTimeMillis());
            core.directory().add(name);

            Optional<Punishment> ban = core.punishments().findActive(PunishmentType.BAN, uuid.toString());
            if (ban.isEmpty() && ip != null) {
                ban = core.punishments().findActiveByIp(PunishmentType.IPBAN, ip);
            }
            if (ban.isPresent()) {
                Punishment p = ban.get();
                Map<String, String> vars = core.messages().vars(p);
                vars.put("player", name);
                String key = p.type() == PunishmentType.IPBAN ? "screens.ip-ban" : "screens.ban";
                return Optional.of(core.messages().screen(key, vars));
            }

            if (core.platform().enforcesChat()) {
                core.muteCache().load(uuid);
            }
        } catch (SQLException e) {
            core.logger().error("Login check failed for {}: {}", name, e.getMessage());
            if (!core.config().bool("settings.fail-open", true)) {
                return Optional.of(core.messages().get("login-error"));
            }
        }
        return Optional.empty();
    }
}
