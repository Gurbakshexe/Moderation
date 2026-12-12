package exe.gurbaksh.moderation.config;

import exe.gurbaksh.moderation.model.Punishment;
import exe.gurbaksh.moderation.model.PunishmentType;
import exe.gurbaksh.moderation.text.Text;
import exe.gurbaksh.moderation.text.TimeUtil;
import net.kyori.adventure.text.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads messages.yml, fills placeholders and builds components. */
public final class Messages {

    private final YamlConfig messages;
    private final YamlConfig config;

    public Messages(YamlConfig messages, YamlConfig config) {
        this.messages = messages;
        this.config = config;
    }

    /** Builds a placeholder map from alternating key / value arguments. */
    public static Map<String, String> vars(String... kv) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(kv[i], kv[i + 1]);
        }
        return map;
    }

    public boolean has(String key) {
        return messages.has(key);
    }

    public String raw(String key) {
        return messages.string(key, "&c[missing message: " + key + "]");
    }

    public String format(String key, Map<String, String> vars) {
        return fill(raw(key), vars);
    }

    public Component get(String key, Map<String, String> vars) {
        return Text.component(format(key, vars));
    }

    public Component get(String key) {
        return get(key, Map.of());
    }

    /** Joins a list-type message with new lines (used for ban screens and multi-line replies). */
    public String formatLines(String key, Map<String, String> vars) {
        List<String> lines = messages.list(key);
        if (lines.isEmpty()) {
            return fill("&c[missing message: " + key + "]", vars);
        }
        return fill(String.join("\n", lines), vars);
    }

    public Component screen(String key, Map<String, String> vars) {
        return Text.component(formatLines(key, vars));
    }

    public List<String> lines(String key) {
        return messages.list(key);
    }

    private String fill(String template, Map<String, String> vars) {
        String out = template.replace("{prefix}", messages.string("prefix", "&#00B5FFMODERATION &7▶"));
        return Text.fill(out, vars);
    }

    // ───────────────────────── punishment placeholders ─────────────────────────

    public String formatDate(long millis) {
        ZoneId zone;
        try {
            zone = ZoneId.of(config.string("settings.timezone", "UTC"));
        } catch (Exception e) {
            zone = ZoneOffset.UTC;
        }
        DateTimeFormatter formatter;
        try {
            formatter = DateTimeFormatter.ofPattern(config.string("settings.date-format", "dd MMM yyyy, HH:mm"));
        } catch (Exception e) {
            formatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
        }
        return formatter.withZone(zone).format(Instant.ofEpochMilli(millis));
    }

    public Map<String, String> vars(Punishment p) {
        long now = System.currentTimeMillis();
        Map<String, String> v = new LinkedHashMap<>();
        v.put("id", String.valueOf(p.id()));
        v.put("type", raw("types." + p.type().key()));
        v.put("player", p.targetName() == null ? "?" : p.targetName());
        v.put("staff", p.staffName());
        v.put("reason", p.reason());
        v.put("date", formatDate(p.created()));
        v.put("server", p.server() == null ? "" : p.server());
        v.put("appeal", config.string("settings.appeal", ""));
        if (p.permanent()) {
            v.put("duration", raw("words.permanent"));
            v.put("expires", raw("words.never"));
            v.put("remaining", raw("words.permanent"));
        } else {
            v.put("duration", TimeUtil.format(p.expires() - p.created()));
            v.put("expires", formatDate(p.expires()));
            v.put("remaining", TimeUtil.format(Math.max(0, p.expires() - now)));
        }
        v.put("status", status(p, now));
        return v;
    }

    private String status(Punishment p, long now) {
        if (p.type() == PunishmentType.KICK) {
            return raw("words.none");
        }
        if (!p.active()) {
            return raw("words.removed");
        }
        return p.expired(now) ? raw("words.expired") : raw("words.active");
    }
}
