package exe.gurbaksh.moderation.platform;

import net.kyori.adventure.text.Component;

import java.util.UUID;

/** Platform neutral command sender (player or console). */
public interface Actor {

    String name();

    /** Null for the console. */
    UUID uuid();

    boolean hasPermission(String node);

    void send(Component message);
}
