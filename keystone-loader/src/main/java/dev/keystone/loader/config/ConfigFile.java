package dev.keystone.loader.config;

import dev.keystone.api.config.ConfigSpec;
import dev.keystone.api.config.ModConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A mod config backed by a small TOML-subset file ({@code key = value}, {@code #} comments).
 * Missing or invalid values fall back to the default and the file is rewritten with every key,
 * so users always see the full, commented set of options. Version-independent; every adapter uses it.
 */
public final class ConfigFile implements ModConfig {
    private final Path file;
    private final ConfigSpec spec;
    private final Map<String, Object> values = new HashMap<String, Object>();
    private final List<String> warnings = new ArrayList<String>();

    private ConfigFile(Path file, ConfigSpec spec) { this.file = file; this.spec = spec; }

    /**
     * Loads (or creates) a config file and writes it back normalised.
     * @param file the file, e.g. {@code config/glowberries.toml}
     * @param spec the mod's spec
     * @return the loaded config
     * @throws IOException if the file cannot be read or written
     */
    public static ConfigFile load(Path file, ConfigSpec spec) throws IOException {
        ConfigFile c = new ConfigFile(file, spec);
        Map<String, String> raw = new HashMap<String, String>();
        if (Files.exists(file)) {
            int n = 0;
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                n++;
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#")) continue;
                int eq = t.indexOf('=');
                if (eq < 0) { c.warnings.add("line " + n + ": expected key = value"); continue; }
                raw.put(t.substring(0, eq).trim(), t.substring(eq + 1).trim());
            }
        }
        for (ConfigSpec.Key<?> k : spec.keys()) {
            String r = raw.remove(k.path());
            Object v = k.defaultValue();
            if (r != null) {
                Object parsed = parse(k, r);
                if (parsed == null) c.warnings.add(k.path() + ": invalid value '" + r + "', using default " + k.defaultValue());
                else v = parsed;
            }
            c.values.put(k.path(), v);
        }
        for (String unknown : raw.keySet()) c.warnings.add(unknown + ": unknown key (dropped)");
        c.save();
        return c;
    }

    static Object parse(ConfigSpec.Key<?> k, String r) {
        if (k.type() == Boolean.class) return r.equals("true") ? Boolean.TRUE : r.equals("false") ? Boolean.FALSE : null;
        if (k.type() == Integer.class) {
            try { int i = Integer.parseInt(r); return i < k.min() || i > k.max() ? null : Integer.valueOf(i); }
            catch (NumberFormatException e) { return null; }
        }
        if (r.length() >= 2 && r.startsWith("\"") && r.endsWith("\""))
            return r.substring(1, r.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
        return null;
    }

    static String format(Object v) {
        if (v instanceof String) return "\"" + ((String) v).replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        return String.valueOf(v);
    }

    /**
     * Writes the current values to disk.
     * @throws IOException on write failure
     */
    public void save() throws IOException {
        StringBuilder b = new StringBuilder("# Keystone mod config. Edit values and restart.\n");
        for (ConfigSpec.Key<?> k : spec.keys()) {
            b.append('\n');
            if (k.comment() != null && !k.comment().isEmpty()) b.append("# ").append(k.comment()).append('\n');
            if (k.type() == Integer.class && (k.min() != Integer.MIN_VALUE || k.max() != Integer.MAX_VALUE))
                b.append("# Range: ").append(k.min()).append(" to ").append(k.max()).append('\n');
            b.append("# Default: ").append(format(k.defaultValue())).append('\n');
            b.append(k.path()).append(" = ").append(format(values.get(k.path()))).append('\n');
        }
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Files.write(file, b.toString().getBytes(StandardCharsets.UTF_8));
    }

    /** @return problems found while loading */
    public List<String> warnings() { return warnings; }
    /** @return the file */
    public Path file() { return file; }

    @SuppressWarnings("unchecked")
    @Override public <T> T get(ConfigSpec.Key<T> key) { return (T) values.get(key.path()); }

    @Override public <T> void set(ConfigSpec.Key<T> key, T value) {
        if (!values.containsKey(key.path())) throw new IllegalArgumentException("Unknown key " + key.path());
        if (parse(key, format(value)) == null) throw new IllegalArgumentException(key.path() + ": invalid value " + value);
        values.put(key.path(), value);
        try { save(); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
    }
}
