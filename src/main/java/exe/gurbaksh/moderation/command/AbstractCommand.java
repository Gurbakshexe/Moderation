package exe.gurbaksh.moderation.command;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.config.Messages;
import exe.gurbaksh.moderation.model.PlayerRecord;
import exe.gurbaksh.moderation.platform.Actor;
import net.kyori.adventure.text.Component;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

abstract class AbstractCommand implements ModCommand {

    protected final ModerationCore core;
    private final String name;

    protected AbstractCommand(ModerationCore core, String name) {
        this.core = core;
        this.name = name;
    }

    @Override
    public String name() {
        return name;
    }

    protected void send(Actor actor, String key, Map<String, String> vars) {
        actor.send(core.messages().get(key, vars));
    }

    protected void usage(Actor actor) {
        send(actor, "usage." + name, Map.of());
    }

    /** Looks the player up by name. Sends "player-not-found" and returns null when unknown. */
    protected PlayerRecord resolve(Actor actor, String playerName) throws SQLException {
        Optional<PlayerRecord> record = core.players().findByName(playerName);
        if (record.isEmpty()) {
            send(actor, "player-not-found", Messages.vars("player", playerName));
            return null;
        }
        return record.get();
    }

    /** Tab completion: player names for the first argument only. */
    @Override
    public List<String> suggest(Actor actor, String[] args) {
        if (args.length == 1) {
            return core.directory().suggest(args[0]);
        }
        return Collections.emptyList();
    }

    protected Component component(String key, Map<String, String> vars) {
        return core.messages().get(key, vars);
    }
}
