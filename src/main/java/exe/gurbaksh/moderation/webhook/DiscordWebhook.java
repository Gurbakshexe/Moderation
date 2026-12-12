package exe.gurbaksh.moderation.webhook;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.config.YamlConfig;
import exe.gurbaksh.moderation.text.Text;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** Sends a professional embed to a Discord webhook for every punishment. Fully non-blocking. */
public final class DiscordWebhook {

    private static final String[] FIELD_ORDER = {"player", "staff", "reason", "duration", "expires", "id", "server"};

    private final ModerationCore core;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public DiscordWebhook(ModerationCore core) {
        this.core = core;
    }

    public void send(String action, Map<String, String> rawVars) {
        Map<String, String> vars = new java.util.LinkedHashMap<>();
        rawVars.forEach((k, v) -> vars.put(k, Text.strip(v)));
        YamlConfig cfg = core.config();
        if (!cfg.bool("webhook.enabled", false)) {
            return;
        }
        String url = cfg.string("webhook.url", "").trim();
        if (!url.startsWith("https://")) {
            return;
        }
        String base = "webhook.embeds." + action;
        if (!cfg.has(base + ".title")) {
            return;
        }

        String title = Text.fill(cfg.string(base + ".title", action), vars);
        String description = Text.fill(cfg.string(base + ".description", ""), vars);
        int color = parseColor(cfg.string(base + ".color", "#00B5FF"));

        StringBuilder json = new StringBuilder(512);
        json.append('{');
        json.append("\"username\":").append(quote(cfg.string("webhook.username", "Moderation"))).append(',');
        String avatar = cfg.string("webhook.avatar-url", "");
        if (!avatar.isBlank()) {
            json.append("\"avatar_url\":").append(quote(avatar)).append(',');
        }
        json.append("\"allowed_mentions\":{\"parse\":[]},");
        json.append("\"embeds\":[{");
        json.append("\"title\":").append(quote(title)).append(',');
        json.append("\"description\":").append(quote(description)).append(',');
        json.append("\"color\":").append(color).append(',');

        json.append("\"fields\":[");
        boolean first = true;
        for (String key : FIELD_ORDER) {
            String value = vars.get(key);
            if (value == null || value.isBlank()) {
                continue;
            }
            if (!first) {
                json.append(',');
            }
            first = false;
            String label = cfg.string("webhook.labels." + key, key);
            boolean inline = !key.equals("reason");
            json.append("{\"name\":").append(quote(label))
                    .append(",\"value\":").append(quote(truncate(value, 1000)))
                    .append(",\"inline\":").append(inline).append('}');
        }
        json.append("],");

        String thumb = cfg.string("webhook.thumbnail", "");
        if (!thumb.isBlank() && vars.containsKey("uuid")) {
            json.append("\"thumbnail\":{\"url\":").append(quote(Text.fill(thumb, vars))).append("},");
        }
        String footer = Text.fill(cfg.string("webhook.footer", ""), Map.of("server", core.serverName()));
        if (!footer.isBlank()) {
            json.append("\"footer\":{\"text\":").append(quote(footer)).append("},");
        }
        json.append("\"timestamp\":").append(quote(Instant.now().toString()));
        json.append("}]}");

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(json.toString(), StandardCharsets.UTF_8))
                    .build();
            client.sendAsync(request, HttpResponse.BodyHandlers.discarding()).whenComplete((response, error) -> {
                if (error != null) {
                    core.logger().warn("Webhook request failed: {}", error.getMessage());
                } else if (response.statusCode() >= 400) {
                    core.logger().warn("Webhook returned HTTP {}", response.statusCode());
                }
            });
        } catch (IllegalArgumentException e) {
            core.logger().warn("Invalid webhook URL in config.yml");
        }
    }

    private static int parseColor(String hex) {
        try {
            return Integer.parseInt(hex.replace("#", "").trim(), 16);
        } catch (NumberFormatException e) {
            return 0x00B5FF;
        }
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private static String quote(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 2).append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
