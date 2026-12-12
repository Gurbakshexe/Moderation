package exe.gurbaksh.moderation.paper;

import exe.gurbaksh.moderation.platform.Platform;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.slf4j.Logger;

import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.Collection;
import java.util.UUID;

final class PaperPlatform implements Platform {

    private final ModerationPaper plugin;

    PaperPlatform(ModerationPaper plugin) {
        this.plugin = plugin;
    }

    @Override
    public Logger logger() {
        return plugin.getSLF4JLogger();
    }

    @Override
    public Path dataDirectory() {
        return plugin.getDataFolder().toPath();
    }

    @Override
    public Collection<String> onlinePlayerNames() {
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
    }

    @Override
    public boolean isOnline(UUID uuid) {
        return Bukkit.getPlayer(uuid) != null;
    }

    @Override
    public boolean hasBypass(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        return player != null && player.hasPermission("moderation.bypass");
    }

    @Override
    public void kick(UUID uuid, Component reason) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            kickPlayer(player, reason);
        }
    }

    @Override
    public void kickByIp(String ip, Component reason) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            InetSocketAddress address = player.getAddress();
            if (address != null && address.getAddress() != null && ip.equals(address.getAddress().getHostAddress())) {
                kickPlayer(player, reason);
            }
        }
    }

    /** Entity scheduler: safe on Paper and required on Folia. */
    private void kickPlayer(Player player, Component reason) {
        player.getScheduler().run(plugin, task -> player.kick(reason), null);
    }

    @Override
    public void broadcast(String permission, Component message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission(permission)) {
                player.sendMessage(message);
            }
        }
        Bukkit.getConsoleSender().sendMessage(message);
    }

    @Override
    public boolean knowsNetwork() {
        return false;
    }

    @Override
    public boolean enforcesChat() {
        return true;
    }
}
