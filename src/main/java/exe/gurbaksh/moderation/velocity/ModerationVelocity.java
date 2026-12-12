package exe.gurbaksh.moderation.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.command.ModCommand;
import org.slf4j.Logger;

import java.nio.file.Path;

/** Velocity entry point. */
@Plugin(
        id = "moderation",
        name = "Moderation",
        version = "1.0",
        authors = {"Gurbaksh"}
)
public final class ModerationVelocity {

    private final ProxyServer server;
    private final Logger logger;
    private final Path dataDirectory;
    private ModerationCore core;

    @Inject
    public ModerationVelocity(ProxyServer server, Logger logger, @DataDirectory Path dataDirectory) {
        this.server = server;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onInitialize(ProxyInitializeEvent event) {
        try {
            core = ModerationCore.start(new VelocityPlatform(server, logger, dataDirectory));
        } catch (Exception e) {
            logger.error("Moderation could not start. Check the database settings in config.yml.", e);
            return;
        }

        server.getEventManager().register(this, new VelocityListener(core));

        CommandManager manager = server.getCommandManager();
        for (ModCommand command : core.commands().values()) {
            CommandMeta meta = manager.metaBuilder(command.name()).plugin(this).build();
            manager.register(meta, new VelocityCommand(core, command));
        }
    }

    @Subscribe
    public void onShutdown(ProxyShutdownEvent event) {
        if (core != null) {
            core.shutdown();
        }
    }
}
