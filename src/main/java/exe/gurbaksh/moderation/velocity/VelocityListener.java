package exe.gurbaksh.moderation.velocity;

import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.event.EventTask;
import exe.gurbaksh.moderation.ModerationCore;

import java.net.InetSocketAddress;

final class VelocityListener {

    private final ModerationCore core;

    VelocityListener(ModerationCore core) {
        this.core = core;
    }

    /** Async task: the proxy waits for the database check without blocking its event loop. */
    @Subscribe(order = PostOrder.EARLY)
    public EventTask onLogin(LoginEvent event) {
        return EventTask.async(() -> {
            if (!event.getResult().isAllowed()) {
                return;
            }
            Player player = event.getPlayer();
            InetSocketAddress address = player.getRemoteAddress();
            String ip = address != null && address.getAddress() != null ? address.getAddress().getHostAddress() : null;
            core.login().handleLogin(player.getUniqueId(), player.getUsername(), ip)
                    .ifPresent(screen -> event.setResult(ResultedEvent.ComponentResult.denied(screen)));
        });
    }
}
