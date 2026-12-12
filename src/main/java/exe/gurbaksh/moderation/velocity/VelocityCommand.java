package exe.gurbaksh.moderation.velocity;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.command.ModCommand;
import exe.gurbaksh.moderation.platform.Actor;
import net.kyori.adventure.text.Component;

import java.util.List;
import java.util.UUID;

final class VelocityCommand implements SimpleCommand {

    private final ModerationCore core;
    private final ModCommand command;

    VelocityCommand(ModerationCore core, ModCommand command) {
        this.core = core;
        this.command = command;
    }

    @Override
    public void execute(Invocation invocation) {
        core.dispatcher().run(command, new VelocityActor(invocation.source(), core.messages().raw("words.console")),
                invocation.arguments());
    }

    @Override
    public List<String> suggest(Invocation invocation) {
        return core.dispatcher().complete(command,
                new VelocityActor(invocation.source(), core.messages().raw("words.console")), invocation.arguments());
    }

    /** Permission is checked in execute() so the configurable no-permission message is used. */
    @Override
    public boolean hasPermission(Invocation invocation) {
        return true;
    }

    private static final class VelocityActor implements Actor {

        private final CommandSource source;
        private final String consoleName;

        VelocityActor(CommandSource source, String consoleName) {
            this.source = source;
            this.consoleName = consoleName;
        }

        @Override
        public String name() {
            return source instanceof Player player ? player.getUsername() : consoleName;
        }

        @Override
        public UUID uuid() {
            return source instanceof Player player ? player.getUniqueId() : null;
        }

        @Override
        public boolean hasPermission(String node) {
            return source.hasPermission(node);
        }

        @Override
        public void send(Component message) {
            source.sendMessage(message);
        }
    }
}
