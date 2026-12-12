package exe.gurbaksh.moderation.model;

public enum PunishmentType {
    BAN,
    IPBAN,
    MUTE,
    KICK;

    public String key() {
        return name().toLowerCase();
    }
}
