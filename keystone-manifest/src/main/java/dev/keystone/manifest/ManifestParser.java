package dev.keystone.manifest;

import com.google.gson.*;
import java.io.Reader;
import java.io.StringReader;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Parses and validates {@code keystone.mod.json}. Never throws on bad input; all issues are
 * returned as {@link Problem}s so the loader can show them on its error screen.
 */
public final class ManifestParser {
    /** File name inside a mod jar. */
    public static final String FILE_NAME = "keystone.mod.json";
    /** Current schema version. */
    public static final int SCHEMA = 1;
    /** API modules known to this loader version. */
    public static final Set<String> KNOWN_MODULES = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "core", "events", "world", "blocks", "items", "entities", "gui", "rendering", "networking", "worldgen",
            "data", "config", "commands", "sounds", "particles", "storage", "enchant", "effects", "compat")));
    private static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_]{1,63}");
    private static final Pattern CLASS_NAME = Pattern.compile("([A-Za-z_$][A-Za-z0-9_$]*\\.)*[A-Za-z_$][A-Za-z0-9_$]*");
    private static final Pattern PY_ENTRY = Pattern.compile("[a-zA-Z_][a-zA-Z0-9_.]*:[A-Za-z_][A-Za-z0-9_]*");
    private static final Set<String> KNOWN_KEYS = new HashSet<String>(Arrays.asList("$schema", "schema", "id", "version", "name",
            "description", "authors", "license", "icon", "mixins", "contact", "api", "modules", "entrypoints", "depends", "optional",
            "breaks", "side", "direct", "origin", "mcVersion", "provides"));

    /** Result of parsing. */
    public static final class Result {
        private final ModManifest manifest; private final List<Problem> problems;
        Result(ModManifest m, List<Problem> p) { manifest = m; problems = Collections.unmodifiableList(p); }
        /** @return the manifest, or null if it could not be built */ public ModManifest manifest() { return manifest; }
        /** @return all problems */ public List<Problem> problems() { return problems; }
        /** @return whether there are no errors (warnings allowed) */
        public boolean ok() { for (Problem p : problems) if (p.severity() == Problem.Severity.ERROR) return false; return manifest != null; }
    }

    private ManifestParser() {}

    /**
     * @param json manifest text
     * @return result
     */
    public static Result parse(String json) { return parse(new StringReader(json)); }

    /**
     * @param reader manifest source
     * @return result
     */
    public static Result parse(Reader reader) {
        List<Problem> out = new ArrayList<Problem>();
        JsonObject o;
        try {
            JsonElement e = JsonParser.parseReader(reader);
            if (!e.isJsonObject()) { out.add(err("$", "Manifest must be a JSON object")); return new Result(null, out); }
            o = e.getAsJsonObject();
        } catch (JsonParseException ex) {
            out.add(err("$", "Not valid JSON: " + ex.getMessage()));
            return new Result(null, out);
        }
        for (String k : o.keySet()) if (!KNOWN_KEYS.contains(k)) out.add(warn(k, "Unknown field '" + k + "' (ignored)"));

        Integer schema = integer(o, "schema", out);
        if (schema == null) out.add(err("schema", "Missing required field 'schema'"));
        else if (schema != SCHEMA) out.add(err("schema", "Unsupported schema " + schema + "; this loader understands schema " + SCHEMA));

        String id = str(o, "id", true, out);
        if (id != null && !MOD_ID.matcher(id).matches())
            out.add(err("id", "Mod id '" + id + "' must be 2-64 chars: lowercase letters, digits, underscore, starting with a letter"));
        String version = str(o, "version", true, out);
        if (version != null) try { Version.parse(version); } catch (IllegalArgumentException ex) {
            out.add(warn("version", "Version '" + version + "' is not dotted-numeric; dependency ranges against it will not work"));
        }
        String name = str(o, "name", false, out);
        String api = str(o, "api", true, out);
        range("api", api, out);
        String side = str(o, "side", false, out);
        if (side == null) side = "both";
        else if (!Arrays.asList("client", "server", "both").contains(side)) out.add(err("side", "side must be client, server or both"));
        String origin = str(o, "origin", false, out);
        if (origin == null) origin = "keystone";
        String mcVersion = str(o, "mcVersion", false, out);
        if (!"keystone".equals(origin) && mcVersion == null) out.add(err("mcVersion", "Converted mods (origin " + origin + ") must pin mcVersion"));

        List<String> authors = strList(o, "authors", out);
        List<String> modules = strList(o, "modules", out);
        if (modules.isEmpty()) modules = Collections.singletonList("core");
        for (int i = 0; i < modules.size(); i++)
            if (!KNOWN_MODULES.contains(modules.get(i))) out.add(err("modules[" + i + "]", "Unknown API module '" + modules.get(i) + "'"));

        Map<String, String> entry = strMap(o, "entrypoints", out);
        // converted mods are started by their own loader's entrypoints (the compatibility runtime), not Keystone's
        if (entry.isEmpty() && "keystone".equals(origin)) out.add(err("entrypoints", "At least one entrypoint (main, client or python) is required"));
        for (Map.Entry<String, String> en : entry.entrySet()) {
            String k = en.getKey(), v = en.getValue();
            if (k.equals("python")) out.add(err("entrypoints.python", "the 'python' entrypoint was replaced: use \"main\": \"py:package.module:function\""));
            else if ((k.equals("main") || k.equals("client")) && v.startsWith("py:")) { if (!PY_ENTRY.matcher(v.substring(3)).matches()) out.add(err("entrypoints." + k, "Python entrypoint must look like 'py:package.module:function'")); }
            else if (k.equals("main") || k.equals("client")) { if (!CLASS_NAME.matcher(v).matches()) out.add(err("entrypoints." + k, "'" + v + "' is not a Java class name (or 'py:module:function' for Python)")); }
            else out.add(warn("entrypoints." + k, "Unknown entrypoint kind '" + k + "'"));
        }
        Map<String, String> depends = strMap(o, "depends", out), optional = strMap(o, "optional", out);
        for (Map.Entry<String, String> en : depends.entrySet()) {
            range("depends." + en.getKey(), en.getValue(), out);
            if (en.getKey().equals(id)) out.add(err("depends." + id, "A mod cannot depend on itself"));
        }
        for (Map.Entry<String, String> en : optional.entrySet()) range("optional." + en.getKey(), en.getValue(), out);

        List<DirectModule> direct = new ArrayList<DirectModule>();
        if (o.has("direct")) {
            if (!o.get("direct").isJsonArray()) out.add(err("direct", "direct must be an array"));
            else {
                JsonArray arr = o.getAsJsonArray("direct");
                for (int i = 0; i < arr.size(); i++) {
                    String p = "direct[" + i + "]";
                    if (!arr.get(i).isJsonObject()) { out.add(err(p, "must be an object")); continue; }
                    JsonObject d = arr.get(i).getAsJsonObject();
                    String vr = str(d, "versions", true, out, p + ".");
                    String en = str(d, "entry", false, out, p + ".");
                    String mx = str(d, "mixins", false, out, p + ".");
                    if (en == null && mx == null) out.add(err(p, "A direct module needs an entry class, a mixins config, or both"));
                    if (en != null && !CLASS_NAME.matcher(en).matches()) out.add(err(p + ".entry", "'" + en + "' is not a Java class name"));
                    boolean req = d.has("required") && d.get("required").isJsonPrimitive() && d.get("required").getAsBoolean();
                    if (vr != null && range(p + ".versions", vr, out)) direct.add(new DirectModule(vr, en, mx, req));
                }
            }
        }
        boolean fatal = false;
        for (Problem pr : out) if (pr.severity() == Problem.Severity.ERROR) fatal = true;
        ModManifest m = fatal ? null : new ModManifest(schema, id, version, name == null ? id : name, str(o, "license", false, out),
                api, side, origin, mcVersion, authors, modules, entry, depends, optional, direct);
        if (m != null) { m.description = str(o, "description", false, out); m.icon = str(o, "icon", false, out); m.mixins = str(o, "mixins", false, out); m.provides = strList(o, "provides", out); }
        return new Result(m, out);
    }

    private static boolean range(String path, String text, List<Problem> out) {
        if (text == null) return false;
        try { VersionRange.parse(text); return true; }
        catch (IllegalArgumentException ex) { out.add(err(path, "Bad version range '" + text + "': " + ex.getMessage())); return false; }
    }
    private static Integer integer(JsonObject o, String k, List<Problem> out) {
        if (!o.has(k)) return null;
        JsonElement e = o.get(k);
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) return e.getAsInt();
        out.add(err(k, k + " must be a number")); return null;
    }
    private static String str(JsonObject o, String k, boolean required, List<Problem> out) { return str(o, k, required, out, ""); }
    private static String str(JsonObject o, String k, boolean required, List<Problem> out, String prefix) {
        if (!o.has(k) || o.get(k).isJsonNull()) { if (required) out.add(err(prefix + k, "Missing required field '" + k + "'")); return null; }
        JsonElement e = o.get(k);
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() && !e.getAsString().isEmpty()) return e.getAsString();
        out.add(err(prefix + k, k + " must be a non-empty string")); return null;
    }
    private static List<String> strList(JsonObject o, String k, List<Problem> out) {
        List<String> r = new ArrayList<String>();
        if (!o.has(k)) return r;
        if (!o.get(k).isJsonArray()) { out.add(err(k, k + " must be an array of strings")); return r; }
        for (JsonElement e : o.getAsJsonArray(k)) {
            if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) r.add(e.getAsString());
            else out.add(err(k, k + " must contain only strings"));
        }
        return r;
    }
    private static Map<String, String> strMap(JsonObject o, String k, List<Problem> out) {
        Map<String, String> r = new LinkedHashMap<String, String>();
        if (!o.has(k)) return r;
        if (!o.get(k).isJsonObject()) { out.add(err(k, k + " must be an object")); return r; }
        for (Map.Entry<String, JsonElement> e : o.getAsJsonObject(k).entrySet()) {
            if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isString()) r.put(e.getKey(), e.getValue().getAsString());
            else out.add(err(k + "." + e.getKey(), "must be a string"));
        }
        return r;
    }
    static Problem err(String p, String m) { return new Problem(Problem.Severity.ERROR, p, m); }
    static Problem warn(String p, String m) { return new Problem(Problem.Severity.WARNING, p, m); }
}
