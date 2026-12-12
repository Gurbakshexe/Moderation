package exe.gurbaksh.moderation.command;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.config.Messages;
import exe.gurbaksh.moderation.model.PlayerRecord;
import exe.gurbaksh.moderation.model.Punishment;
import exe.gurbaksh.moderation.model.PunishmentType;
import exe.gurbaksh.moderation.platform.Actor;
import exe.gurbaksh.moderation.text.Text;

import java.util.Map;
import java.util.Optional;

/** /checkban <player> - shows whether the player is banned (directly or by IP) and why. */
public final class CheckBanCommand extends AbstractCommand {

    public CheckBanCommand(ModerationCore core) {
        super(core, "checkban");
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

        Optional<Punishment> ban = core.punishments().findActive(PunishmentType.BAN, target.uuid().toString());
        if (ban.isEmpty() && target.ip() != null) {
            ban = core.punishments().findActiveByIp(PunishmentType.IPBAN, target.ip());
        }
        if (ban.isEmpty()) {
            send(actor, "checkban.not-banned", Messages.vars("player", target.name()));
            return;
        }

        Map<String, String> vars = core.messages().vars(ban.get());
        vars.put("player", target.name());
        for (String line : core.messages().lines("checkban.banned")) {
            String filled = Text.fill(line.replace("{prefix}", core.messages().raw("prefix")), vars);
            actor.send(Text.component(filled));
        }
    }
}
