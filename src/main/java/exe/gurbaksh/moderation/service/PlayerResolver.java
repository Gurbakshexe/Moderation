package exe.gurbaksh.moderation.service;

import exe.gurbaksh.moderation.ModerationCore;
import exe.gurbaksh.moderation.model.PlayerRecord;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a typed name into a player. Known players come from the database. For players who
 * never joined, settings.unknown-players decides: disabled (default), mojang, or offline.
 */
public final class PlayerResolver {

    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final Pattern JSON_ID = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"");
    private static final Pattern JSON_NAME = Pattern.compile("\"name\"\\s*:\\s*\"([A-Za-z0-9_]{1,16})\"");

    private final ModerationCore core;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public PlayerResolver(ModerationCore core) {
        this.core = core;
    }

    public Optional<PlayerRecord> resolve(String name) throws SQLException {
        Optional<PlayerRecord> known = core.players().findByName(name);
        if (known.isPresent()) {
            return known;
        }
        if (!VALID_NAME.matcher(name).matches()) {
            return Optional.empty(); // also covers Bedrock ".name" players: they must have joined once
        }

        String mode = core.config().string("settings.unknown-players", "disabled").toLowerCase(Locale.ROOT);
        UUID uuid;
        String properName = name;
        switch (mode) {
            case "offline" -> uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
            case "mojang" -> {
                String[] profile = mojangLookup(name);
                if (profile == null) {
                    return Optional.empty();
                }
                uuid = UUID.fromString(profile[0].replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
                properName = profile[1];
            }
            default -> {
                return Optional.empty();
            }
        }

        long now = System.currentTimeMillis();
        core.players().upsert(uuid, properName, null, now);
        core.directory().add(properName);
        return Optional.of(new PlayerRecord(uuid, properName, null, now, now));
    }

    /** Returns {uuidWithoutDashes, properName} or null. */
    private String[] mojangLookup(String name) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(
                            "https://api.mojang.com/users/profiles/minecraft/" + URLEncoder.encode(name, StandardCharsets.UTF_8)))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            Matcher id = JSON_ID.matcher(response.body());
            Matcher nm = JSON_NAME.matcher(response.body());
            if (id.find() && nm.find()) {
                return new String[]{id.group(1), nm.group(1)};
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            core.logger().warn("Mojang lookup for {} failed: {}", name, e.getMessage());
        }
        return null;
    }
}
