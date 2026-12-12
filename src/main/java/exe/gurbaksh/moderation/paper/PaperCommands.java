package exe.gurbaksh.moderation.paper;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.command.ModCommand;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class PaperCommands implements TabExecutor {

    private final ModerationCore core;

    PaperCommands(ModerationCore core) {
        this.core = core;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        ModCommand mod = core.commands().get(command.getName().toLowerCase(Locale.ROOT));
        if (mod == null) {
            return false;
        }
        core.dispatcher().run(mod, actor(sender), args);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        ModCommand mod = core.commands().get(command.getName().toLowerCase(Locale.ROOT));
        if (mod == null) {
            return Collections.emptyList();
        }
        return core.dispatcher().complete(mod, actor(sender), args);
    }

    private PaperActor actor(CommandSender sender) {
        return new PaperActor(sender, core.messages().raw("words.console"));
    }
}
