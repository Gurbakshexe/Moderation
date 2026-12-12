package exe.gurbaksh.moderation.config;

import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Tiny YAML wrapper that works on every platform (Paper, Folia, Velocity).
 * The user's file is read first, the bundled default is used as a fallback
 * so new keys never break an old config.
 */
public final class YamlConfig {

    private final Path file;
    private final String resource;
    private volatile Map<String, Object> values = Collections.emptyMap();
    private volatile Map<String, Object> defaults = Collections.emptyMap();

    public YamlConfig(Path directory, String resource) {
        this.file = directory.resolve(resource);
        this.resource = resource;
    }

    public void load() throws IOException {
        Files.createDirectories(file.getParent());
        if (!Files.exists(file)) {
            try (InputStream in = open()) {
                Files.copy(in, file);
            }
        }
        try (InputStream in = open(); Reader reader = new java.io.InputStreamReader(in, StandardCharsets.UTF_8)) {
            defaults = asMap(new Yaml().load(reader));
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            values = asMap(new Yaml().load(reader));
        }
    }

    private InputStream open() throws IOException {
        InputStream in = YamlConfig.class.getResourceAsStream("/" + resource);
        if (in == null) {
            throw new IOException("Missing bundled resource " + resource);
        }
        return in;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object o) {
        return o instanceof Map ? (Map<String, Object>) o : Collections.emptyMap();
    }

    @SuppressWarnings("unchecked")
    private static Object lookup(Map<String, Object> root, String path) {
        Object current = root;
        for (String part : path.split("\\.")) {
            if (!(current instanceof Map)) {
                return null;
            }
            current = ((Map<String, Object>) current).get(part);
            if (current == null) {
                return null;
            }
        }
        return current;
    }

    private Object get(String path) {
        Object o = lookup(values, path);
        return o != null ? o : lookup(defaults, path);
    }

    public String string(String path, String def) {
        Object o = get(path);
        return o == null ? def : String.valueOf(o);
    }

    public int integer(String path, int def) {
        Object o = get(path);
        if (o instanceof Number n) {
            return n.intValue();
        }
        try {
            return o == null ? def : Integer.parseInt(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public boolean bool(String path, boolean def) {
        Object o = get(path);
        if (o instanceof Boolean b) {
            return b;
        }
        return o == null ? def : Boolean.parseBoolean(String.valueOf(o).trim());
    }

    public List<String> list(String path) {
        Object o = get(path);
        List<String> out = new ArrayList<>();
        if (o instanceof List<?> l) {
            for (Object e : l) {
                out.add(String.valueOf(e));
            }
        } else if (o != null) {
            out.add(String.valueOf(o));
        }
        return out;
    }

    public boolean has(String path) {
        return get(path) != null;
    }
}
