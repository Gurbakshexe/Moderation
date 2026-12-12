package exe.gurbaksh.moderation.command;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.config.Messages;
import exe.gurbaksh.moderation.model.PlayerRecord;
import exe.gurbaksh.moderation.model.PunishmentType;
import exe.gurbaksh.moderation.platform.Actor;

import java.util.Map;

/** /unban /unbanip /unmute */
public final class RevokeCommand extends AbstractCommand {

    private final PunishmentType type;

    public RevokeCommand(ModerationCore core, String name, PunishmentType type) {
        super(core, name);
        this.type = type;
    }

    @Override
    public void execute(Actor actor, String[] args) throws Exception {
        if (args.length < 1) {
            usage(actor);
            return;
        }
        PlayerRecord target = resolve(actor, args[0]);
        if (target == null) {
            return;
        }
        Map<String, String> vars = Messages.vars("player", target.name());

        if (type == PunishmentType.IPBAN && (target.ip() == null || target.ip().isBlank())) {
            send(actor, "no-ip", vars);
            return;
        }
        if (core.service().revoke(name(), type, target, actor)) {
            send(actor, "success." + name(), vars);
        } else {
            send(actor, "not-active." + type.key(), vars);
        }
    }
}
