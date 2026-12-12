package exe.gurbaksh.moderation.command;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.platform.Actor;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** /moderation [reload] */
public final class PluginCommand extends AbstractCommand {

    public PluginCommand(ModerationCore core) {
        super(core, "moderation");
    }

    @Override
    public String permission() {
        return "moderation.reload";
    }

    @Override
    public void execute(Actor actor, String[] args) throws Exception {
        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            try {
                core.reload();
                send(actor, "reloaded", Map.of());
            } catch (Exception e) {
                core.logger().error("Reload failed - the previous settings are still active", e);
                send(actor, "reload-failed", Map.of());
            }
            return;
        }
        send(actor, "plugin-info", Map.of());
    }

    @Override
    public List<String> suggest(Actor actor, String[] args) {
        if (args.length == 1 && "reload".startsWith(args[0].toLowerCase())) {
            return List.of("reload");
        }
        return Collections.emptyList();
    }
}
