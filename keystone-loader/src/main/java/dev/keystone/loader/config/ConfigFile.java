package dev.keystone.loader.config;

import dev.keystone.api.config.ConfigSpec;
import dev.keystone.api.config.ModConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A mod config backed by a small TOML-subset file ({@code key = value}, {@code #} comments).
 * Missing or invalid values fall back to the default and the file is rewritten with every key,
 * so users always see the full, commented set of options. Version-independent; every adapter uses it.
 * When the server syncs a {@link ConfigSpec#isSynced()} config, {@link #get} returns the server
 * values until {@link #clearRemote()} is called (typically on disconnect).
 */
public final class ConfigFile implements ModConfig {
    private final Path file;
    private final ConfigSpec spec;
    private final Map<String, Object> values = new HashMap<String, Object>();
    private Map<String, Object> remote;
    private final List<String> warnings = new ArrayList<String>();
    private final List<Runnable> listeners = new ArrayList<Runnable>();
    private long loadedMtime;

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
        c.readFromDisk();
        c.save();
        return c;
    }

    private void readFromDisk() throws IOException {
        warnings.clear();
        Map<String, String> raw = new HashMap<String, String>();
        if (Files.exists(file)) {
            int n = 0;
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                n++;
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#")) continue;
                int eq = t.indexOf('=');
                if (eq < 0) { warnings.add("line " + n + ": expected key = value"); continue; }
                raw.put(t.substring(0, eq).trim(), t.substring(eq + 1).trim());
            }
        }
        values.clear();
        for (ConfigSpec.Key<?> k : spec.keys()) {
            String r = raw.remove(k.path());
            Object v = k.defaultValue();
            if (r != null) {
                Object parsed = parse(k, r);
                if (parsed == null) warnings.add(k.path() + ": invalid value '" + r + "', using default " + k.defaultValue());
                else v = parsed;
            }
            values.put(k.path(), v);
        }
        for (String unknown : raw.keySet()) warnings.add(unknown + ": unknown key (dropped)");
        loadedMtime = Files.exists(file) ? Files.getLastModifiedTime(file).toMillis() : 0;
    }

    public static Object parse(ConfigSpec.Key<?> k, String r) {
        if (k.type() == Boolean.class) return r.equals("true") ? Boolean.TRUE : r.equals("false") ? Boolean.FALSE : null;
        if (k.type() == Integer.class) {
            try { int i = Integer.parseInt(r); return i < k.min() || i > k.max() ? null : Integer.valueOf(i); }
            catch (NumberFormatException e) { return null; }
        }
        if (r.length() >= 2 && r.startsWith("\"") && r.endsWith("\""))
            return r.substring(1, r.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
        return null;
    }

    public static String format(Object v) {
        if (v instanceof String) return "\"" + ((String) v).replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        return String.valueOf(v);
    }

    /**
     * Writes the current <em>local</em> values to disk (not a remote overlay).
     * @throws IOException on write failure
     */
    public void save() throws IOException {
        StringBuilder b = new StringBuilder("# Keystone mod config. Edit values and restart, or use the in-game config screen.\n");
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
        loadedMtime = Files.getLastModifiedTime(file).toMillis();
    }

    /** @return problems found while loading */
    public List<String> warnings() { return warnings; }
    /** @return the file */
    public Path file() { return file; }
    /** @return the spec */
    public ConfigSpec spec() { return spec; }
    /** @return last loaded or saved file mtime, for change detection */
    public long loadedMtime() { return loadedMtime; }

    /**
     * Snapshot of current effective values, formatted like the file ({@code true}, {@code 4}, {@code "text"}).
     * @return path to formatted value, in declaration order
     */
    public Map<String, String> snapshotFormatted() {
        Map<String, String> m = new LinkedHashMap<String, String>();
        for (ConfigSpec.Key<?> k : spec.keys()) m.put(k.path(), format(get(k)));
        return m;
    }

    /**
     * Applies server-authoritative values in memory; the local file is left unchanged.
     * @param formatted path to formatted values
     */
    public void applyRemote(Map<String, String> formatted) {
        Map<String, Object> next = new HashMap<String, Object>();
        for (ConfigSpec.Key<?> k : spec.keys()) {
            String r = formatted.get(k.path());
            Object v = k.defaultValue();
            if (r != null) {
                Object parsed = parse(k, r);
                if (parsed != null) v = parsed;
            }
            next.put(k.path(), v);
        }
        remote = next;
        notifyListeners();
    }

    /** Drops a server overlay so {@link #get} returns the local file again. */
    public void clearRemote() {
        if (remote == null) return;
        remote = null;
        notifyListeners();
    }

    @SuppressWarnings("unchecked")
    @Override public <T> T get(ConfigSpec.Key<T> key) {
        if (remote != null && remote.containsKey(key.path())) return (T) remote.get(key.path());
        return (T) values.get(key.path());
    }

    @Override public <T> void set(ConfigSpec.Key<T> key, T value) {
        if (!values.containsKey(key.path())) throw new IllegalArgumentException("Unknown key " + key.path());
        if (parse(key, format(value)) == null) throw new IllegalArgumentException(key.path() + ": invalid value " + value);
        values.put(key.path(), value);
        if (remote != null) remote.put(key.path(), value);
        try { save(); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
        notifyListeners();
    }

    @Override public void reload() {
        try {
            if (Files.exists(file)) readFromDisk();
            else {
                for (ConfigSpec.Key<?> k : spec.keys()) values.put(k.path(), k.defaultValue());
                save();
            }
        } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
        notifyListeners();
    }

    @Override public void onChange(Runnable listener) { if (listener != null) listeners.add(listener); }

    @Override public boolean syncedFromServer() { return remote != null; }

    private void notifyListeners() {
        for (Runnable r : listeners) r.run();
    }
}
