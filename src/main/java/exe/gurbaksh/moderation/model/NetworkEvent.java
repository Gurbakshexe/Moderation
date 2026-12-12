package exe.gurbaksh.moderation.model;

/** A message passed between instances (proxy + backends) through the database. */
public record NetworkEvent(long id, String type, String target, String data, String origin) {

    public static final String KICK = "KICK";
    public static final String KICK_IP = "KICKIP";
    public static final String MUTE = "MUTE";
    public static final String BROADCAST = "BROADCAST";
}
