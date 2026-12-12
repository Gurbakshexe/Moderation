package exe.gurbaksh.moderation.text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeUtil {

    private static final Pattern FULL = Pattern.compile("(?:\\d+(?:mo|y|w|d|h|m|s))+", Pattern.CASE_INSENSITIVE);
    private static final Pattern TOKEN = Pattern.compile("(\\d+)(mo|y|w|d|h|m|s)", Pattern.CASE_INSENSITIVE);

    private static final long SECOND = 1000L;
    private static final long MINUTE = 60 * SECOND;
    private static final long HOUR = 60 * MINUTE;
    private static final long DAY = 24 * HOUR;

    private TimeUtil() {
    }

    /** Parses "1d12h30m" style durations. Returns -1 when invalid. */
    public static long parse(String input) {
        if (input == null || !FULL.matcher(input).matches()) {
            return -1;
        }
        Matcher m = TOKEN.matcher(input);
        long total = 0;
        try {
            while (m.find()) {
                long amount = Long.parseLong(m.group(1));
                total = Math.addExact(total, Math.multiplyExact(amount, unit(m.group(2).toLowerCase())));
            }
        } catch (ArithmeticException | NumberFormatException e) {
            return -1;
        }
        return total > 0 ? total : -1;
    }

    private static long unit(String u) {
        return switch (u) {
            case "s" -> SECOND;
            case "m" -> MINUTE;
            case "h" -> HOUR;
            case "d" -> DAY;
            case "w" -> 7 * DAY;
            case "mo" -> 30 * DAY;
            case "y" -> 365 * DAY;
            default -> 0;
        };
    }

    /** Formats milliseconds as e.g. "2d 3h 10m" (largest three units). */
    public static String format(long millis) {
        if (millis < SECOND) {
            return "0s";
        }
        long days = millis / DAY;
        long hours = (millis % DAY) / HOUR;
        long minutes = (millis % HOUR) / MINUTE;
        long seconds = (millis % MINUTE) / SECOND;
        StringBuilder sb = new StringBuilder();
        int parts = 0;
        if (days > 0 && parts < 3) { sb.append(days).append("d "); parts++; }
        if (hours > 0 && parts < 3) { sb.append(hours).append("h "); parts++; }
        if (minutes > 0 && parts < 3) { sb.append(minutes).append("m "); parts++; }
        if (seconds > 0 && parts < 3) { sb.append(seconds).append("s "); }
        return sb.toString().trim();
    }
}
