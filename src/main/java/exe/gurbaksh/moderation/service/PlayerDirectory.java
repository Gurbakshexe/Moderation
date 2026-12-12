package exe.gurbaksh.moderation.service;

import exe.gurbaksh.moderation.ModerationCore;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory list of known player names for tab completion (no database call on tab). */
public final class PlayerDirectory {

    private static final int LIMIT = 3000;

    private final ModerationCore core;
    private final Set<String> names = ConcurrentHashMap.newKeySet();

    public PlayerDirectory(ModerationCore core) {
        this.core = core;
    }

    public void refresh() {
        try {
            names.addAll(core.players().recentNames(LIMIT));
        } catch (SQLException e) {
            core.logger().warn("Could not refresh the player name list: {}", e.getMessage());
        }
    }

    public void add(String name) {
        if (names.size() > 20_000) {
            names.clear(); // refreshed from the database within a minute
        }
        names.add(name);
    }

    public List<String> suggest(String prefix) {
        String p = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        Set<String> merged = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Collection<String> online = core.platform().onlinePlayerNames();
        merged.addAll(online);
        merged.addAll(names);
        List<String> out = new ArrayList<>();
        for (String n : merged) {
            if (n.toLowerCase(Locale.ROOT).startsWith(p)) {
                out.add(n);
                if (out.size() >= 50) {
                    break;
                }
            }
        }
        return out;
    }
}
