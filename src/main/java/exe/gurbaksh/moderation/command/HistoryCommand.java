package exe.gurbaksh.moderation.command;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.config.Messages;
import exe.gurbaksh.moderation.model.PlayerRecord;
import exe.gurbaksh.moderation.model.Punishment;
import exe.gurbaksh.moderation.model.PunishmentType;
import exe.gurbaksh.moderation.platform.Actor;

import java.util.List;
import java.util.Map;

/** /history <player> - how many times the player was punished, and when. */
public final class HistoryCommand extends AbstractCommand {

    public HistoryCommand(ModerationCore core) {
        super(core, "history");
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
        String uuid = target.uuid().toString();
        Map<String, String> base = Messages.vars("player", target.name());

        Map<PunishmentType, Integer> counts = core.punishments().counts(uuid);
        int bans = counts.getOrDefault(PunishmentType.BAN, 0) + counts.getOrDefault(PunishmentType.IPBAN, 0);
        int mutes = counts.getOrDefault(PunishmentType.MUTE, 0);
        int kicks = counts.getOrDefault(PunishmentType.KICK, 0);
        int total = bans + mutes + kicks;

        if (total == 0) {
            send(actor, "history.empty", base);
            return;
        }

        int limit = Math.max(1, core.config().integer("settings.history-limit", 10));
        List<Punishment> entries = core.punishments().history(uuid, limit);

        Map<String, String> summary = Messages.vars(
                "player", target.name(),
                "bans", String.valueOf(bans),
                "mutes", String.valueOf(mutes),
                "kicks", String.valueOf(kicks),
                "total", String.valueOf(total));

        send(actor, "history.header", base);
        send(actor, "history.summary", summary);
        for (Punishment p : entries) {
            actor.send(component("history.entry", core.messages().vars(p)));
        }
        send(actor, "history.footer", Messages.vars(
                "shown", String.valueOf(entries.size()),
                "total", String.valueOf(total)));
    }
}
