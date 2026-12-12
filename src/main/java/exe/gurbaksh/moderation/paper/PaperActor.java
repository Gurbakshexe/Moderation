package exe.gurbaksh.moderation.paper;

import exe.gurbaksh.moderation.platform.Actor;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

final class PaperActor implements Actor {

    private final CommandSender sender;
    private final String consoleName;

    PaperActor(CommandSender sender, String consoleName) {
        this.sender = sender;
        this.consoleName = consoleName;
    }

    @Override
    public String name() {
        return sender instanceof Player ? sender.getName() : consoleName;
    }

    @Override
    public UUID uuid() {
        return sender instanceof Player player ? player.getUniqueId() : null;
    }

    @Override
    public boolean hasPermission(String node) {
        return sender.hasPermission(node);
    }

    @Override
    public void send(Component message) {
        sender.sendMessage(message);
    }
}
