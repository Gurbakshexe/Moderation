package exe.gurbaksh.moderation.command;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.config.Messages;
import exe.gurbaksh.moderation.model.PlayerRecord;
import exe.gurbaksh.moderation.model.Punishment;
import exe.gurbaksh.moderation.model.PunishmentType;
import exe.gurbaksh.moderation.platform.Actor;
import exe.gurbaksh.moderation.text.TimeUtil;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** /ban /tempban /banip /kick /mute /tempmute - one class, configured per command. */
public final class PunishCommand extends AbstractCommand {

    private static final List<String> DURATIONS = List.of("30m", "1h", "6h", "12h", "1d", "3d", "7d", "14d", "30d");

    private final PunishmentType type;
    private final boolean timed;

    public PunishCommand(ModerationCore core, String name, PunishmentType type, boolean timed) {
        super(core, name);
        this.type = type;
        this.timed = timed;
    }

    @Override
    public void execute(Actor actor, String[] args) throws Exception {
        int reasonStart = timed ? 2 : 1;
        if (args.length < reasonStart) {
            usage(actor);
            return;
        }

        String reason = args.length > reasonStart
                ? String.join(" ", Arrays.copyOfRange(args, reasonStart, args.length)).trim()
                : "";
        if (reason.isEmpty()) {
            if (core.config().bool("settings.require-reason", false)) {
                usage(actor);
                return;
            }
            reason = core.config().string("settings.default-reason", "No reason specified");
        }

        long duration = 0;
        if (timed) {
            duration = TimeUtil.parse(args[1]);
            if (duration <= 0) {
                send(actor, "invalid-duration", Map.of());
                return;
            }
        }

        PlayerRecord target = resolve(actor, args[0]);
        if (target == null) {
            return;
        }
        Map<String, String> vars = Messages.vars("player", target.name());

        if (actor.uuid() != null && actor.uuid().equals(target.uuid())) {
            send(actor, "cannot-punish-self", vars);
            return;
        }
        if (type == PunishmentType.KICK && core.platform().knowsNetwork()
                && !core.platform().isOnline(target.uuid())) {
            send(actor, "not-online", vars);
            return;
        }
        if (core.platform().hasBypass(target.uuid())) {
            send(actor, "cannot-punish", vars);
            return;
        }
        if (type == PunishmentType.IPBAN) {
            if (target.ip() == null || target.ip().isBlank()) {
                send(actor, "no-ip", vars);
                return;
            }
            if (core.punishments().findActiveByIp(type, target.ip()).isPresent()) {
                send(actor, "already.ipban", vars);
                return;
            }
        } else if (type != PunishmentType.KICK
                && core.punishments().findActive(type, target.uuid().toString()).isPresent()) {
            send(actor, "already." + type.key(), vars);
            return;
        }

        Punishment p = core.service().punish(name(), type, target, reason, actor, duration);
        actor.send(component("success." + name(), core.messages().vars(p)));
    }

    @Override
    public List<String> suggest(Actor actor, String[] args) {
        if (timed && args.length == 2) {
            String typed = args[1].toLowerCase(Locale.ROOT);
            return DURATIONS.stream().filter(d -> d.startsWith(typed)).toList();
        }
        return super.suggest(actor, args);
    }
}
