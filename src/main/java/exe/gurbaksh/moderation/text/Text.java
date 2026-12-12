package exe.gurbaksh.moderation.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Colour + placeholder helpers. Supports legacy (&amp;c) and hex (&amp;#RRGGBB) codes. */
public final class Text {

    private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z0-9_-]+)}");
    private static final Pattern COLOR_CODES = Pattern.compile("(?i)&#[0-9a-f]{6}|&[0-9a-fk-or]");

    private Text() {
    }

    public static Component component(String legacy) {
        return SERIALIZER.deserialize(legacy == null ? "" : legacy);
    }

    /**
     * Replaces {key} placeholders in a single pass, so a value that itself contains
     * "{something}" is never expanded a second time.
     */
    public static String fill(String template, Map<String, String> vars) {
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder(template.length() + 32);
        while (m.find()) {
            String value = vars.get(m.group(1));
            m.appendReplacement(out, Matcher.quoteReplacement(value != null ? value : m.group()));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Removes legacy and hex colour codes (for Discord and logs). */
    public static String strip(String s) {
        return s == null ? "" : COLOR_CODES.matcher(s).replaceAll("");
    }
}
