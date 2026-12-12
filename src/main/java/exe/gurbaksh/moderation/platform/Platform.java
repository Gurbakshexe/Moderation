package exe.gurbaksh.moderation.platform;

import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.Collection;
import java.util.UUID;

/** Everything the shared core needs from Paper/Folia or Velocity. */
public interface Platform {

    Logger logger();

    Path dataDirectory();

    /** Names of players connected to THIS instance. */
    Collection<String> onlinePlayerNames();

    boolean isOnline(UUID uuid);

    /** True when the player is online here and holds moderation.bypass. */
    boolean hasBypass(UUID uuid);

    void kick(UUID uuid, Component reason);

    void kickByIp(String ip, Component reason);

    /** Sends a message to everyone online here holding the permission, plus the console. */
    void broadcast(String permission, Component message);

    /** True when {@link #isOnline} covers the whole network (the proxy), so offline kicks can be refused. */
    boolean knowsNetwork();

    /** Whether this instance enforces mutes (chat events). The proxy cannot cancel signed chat. */
    boolean enforcesChat();
}
