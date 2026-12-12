package exe.gurbaksh.moderation.command;

import exe.gurbaksh.moderation.platform.Actor;

import java.util.List;

public interface ModCommand {

    String name();

    /** LuckPerms / permission node, e.g. moderation.ban */
    default String permission() {
        return "moderation." + name();
    }

    /** Runs on a worker thread, so blocking database calls are fine. */
    void execute(Actor actor, String[] args) throws Exception;

    /** Runs on the calling thread: must not touch the database. */
    List<String> suggest(Actor actor, String[] args);
}
