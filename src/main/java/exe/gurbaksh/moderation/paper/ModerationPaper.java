package exe.gurbaksh.moderation.paper;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.command.ModCommand;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/** Paper / Folia entry point. */
public final class ModerationPaper extends JavaPlugin {

    private ModerationCore core;

    @Override
    public void onEnable() {
        try {
            core = ModerationCore.start(new PaperPlatform(this));
        } catch (Exception e) {
            getSLF4JLogger().error("Moderation could not start. Check the database settings in config.yml.", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getServer().getPluginManager().registerEvents(new PaperListener(core), this);

        PaperCommands bridge = new PaperCommands(core);
        for (ModCommand command : core.commands().values()) {
            PluginCommand registered = getCommand(command.name());
            if (registered != null) {
                registered.setExecutor(bridge);
                registered.setTabCompleter(bridge);
            }
        }
    }

    @Override
    public void onDisable() {
        if (core != null) {
            core.shutdown();
        }
    }
}
