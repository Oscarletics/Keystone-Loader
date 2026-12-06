package dev.keystone.api.data;

/**
 * Adds a raw file to Keystone's generated data pack, for data the builders do not cover (custom predicates, damage
 * types, other mods' data). The path is relative to the pack root, e.g. {@code data/glowberries/damage_type/zap.json}.
 * The JSON is written as given, so it must match the running game's format; check
 * {@code ctx.features().gameVersion()} to pick one. Prefer files under {@code data/} in the mod jar for static data.
 */
public final class DataFiles {
    private DataFiles() {}

    /**
     * @param path file path inside the pack ({@code data/<ns>/...})
     * @param json the file contents
     */
    public static void add(String path, String json) {
        if (path == null || !path.startsWith("data/") || path.contains("..")) throw new IllegalArgumentException("path must start with data/ : " + path);
        if (json == null) throw new IllegalArgumentException("json is required");
        GeneratedData.addRaw(path, json);
    }
}
