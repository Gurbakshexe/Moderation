package exe.gurbaksh.moderation.paper;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.model.Punishment;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;
import java.util.Locale;

final class PaperListener implements Listener {

    private final ModerationCore core;

    PaperListener(ModerationCore core) {
        this.core = core;
    }

    /** Runs off the main thread, so the database lookup is safe here. */
    @EventHandler(priority = EventPriority.LOW)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        String ip = event.getAddress().getHostAddress();
        core.login().handleLogin(event.getUniqueId(), event.getName(), ip)
                .ifPresent(screen -> event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, screen));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Punishment mute = core.muteCache().get(event.getPlayer().getUniqueId());
        if (mute == null) {
            return;
        }
        event.setCancelled(true);
        event.getPlayer().sendMessage(core.messages().get("muted", core.messages().vars(mute)));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        Punishment mute = core.muteCache().get(player.getUniqueId());
        if (mute == null) {
            return;
        }
        String message = event.getMessage();
        if (message.length() < 2) {
            return;
        }
        String base = message.substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
        List<String> blocked = core.config().list("mute.blocked-commands");
        for (String entry : blocked) {
            if (entry.equalsIgnoreCase(base)) {
                event.setCancelled(true);
                player.sendMessage(core.messages().get("muted", core.messages().vars(mute)));
                return;
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        core.muteCache().remove(event.getPlayer().getUniqueId());
    }
}
