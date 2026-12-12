package exe.gurbaksh.moderation.velocity;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import exe.gurbaksh.moderation.platform.Platform;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.Collection;
import java.util.UUID;

final class VelocityPlatform implements Platform {

    private final ProxyServer server;
    private final Logger logger;
    private final Path dataDirectory;

    VelocityPlatform(ProxyServer server, Logger logger, Path dataDirectory) {
        this.server = server;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Override
    public Logger logger() {
        return logger;
    }

    @Override
    public Path dataDirectory() {
        return dataDirectory;
    }

    @Override
    public Collection<String> onlinePlayerNames() {
        return server.getAllPlayers().stream().map(Player::getUsername).toList();
    }

    @Override
    public boolean isOnline(UUID uuid) {
        return server.getPlayer(uuid).isPresent();
    }

    @Override
    public boolean hasBypass(UUID uuid) {
        return server.getPlayer(uuid).map(p -> p.hasPermission("moderation.bypass")).orElse(false);
    }

    @Override
    public void kick(UUID uuid, Component reason) {
        server.getPlayer(uuid).ifPresent(p -> p.disconnect(reason));
    }

    @Override
    public void kickByIp(String ip, Component reason) {
        for (Player player : server.getAllPlayers()) {
            InetSocketAddress address = player.getRemoteAddress();
            if (address != null && address.getAddress() != null && ip.equals(address.getAddress().getHostAddress())) {
                player.disconnect(reason);
            }
        }
    }

    @Override
    public void broadcast(String permission, Component message) {
        for (Player player : server.getAllPlayers()) {
            if (player.hasPermission(permission)) {
                player.sendMessage(message);
            }
        }
        server.getConsoleCommandSource().sendMessage(message);
    }

    @Override
    public boolean knowsNetwork() {
        return true;
    }

    /** Velocity cannot cancel signed chat on 1.19.1+, so mutes are enforced by the backend servers. */
    @Override
    public boolean enforcesChat() {
        return false;
    }
}
