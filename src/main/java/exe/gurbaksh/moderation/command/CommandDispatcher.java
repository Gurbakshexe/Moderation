package exe.gurbaksh.moderation.command;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.platform.Actor;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

/** Permission check + async execution used by both platform command bridges. */
public final class CommandDispatcher {

    private final ModerationCore core;

    public CommandDispatcher(ModerationCore core) {
        this.core = core;
    }

    public void run(ModCommand command, Actor actor, String[] args) {
        if (!actor.hasPermission(command.permission())) {
            actor.send(core.messages().get("no-permission"));
            return;
        }
        core.async(() -> {
            try {
                command.execute(actor, args);
            } catch (SQLException e) {
                core.logger().error("Database error in /{}", command.name(), e);
                actor.send(core.messages().get("database-error"));
            } catch (Exception e) {
                core.logger().error("Error in /{}", command.name(), e);
                actor.send(core.messages().get("database-error"));
            }
        });
    }

    public List<String> complete(ModCommand command, Actor actor, String[] args) {
        if (!actor.hasPermission(command.permission())) {
            return Collections.emptyList();
        }
        return command.suggest(actor, args);
    }
}
