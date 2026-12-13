package dev.keystone.loader.compat;

import java.io.*;
import java.util.*;

/** The result of converting one Fabric, Forge or NeoForge jar: where the converted jar is, how to start it, and what may not work. */
public final class ConvertedMod {
    /** How well the mod converted. */
    public enum Status {
        /** Every reference resolved. */ CONVERTED,
        /** Loaded, but some references are not provided by Keystone and fail if the mod reaches them. */ WARNINGS,
        /** Not loaded (wrong game version, missing dependency, unsupported feature). */ BLOCKED,
        /** Not loaded on this side (e.g. a client-only mod on a server). */ SKIPPED
    }

    /** "fabric", "forge" or "neoforge". */ public String loader;
    /** The mod's own id (may contain '-'). */ public String originalId;
    /** Keystone id (sanitised). */ public String id;
    /** Name, version, description. */ public String name, version, description = "";
    /** Game version the mod was built for (the declared range). */ public String builtFor = "";
    /** Source jar. */ public File source;
    /** Converted jar in the cache (null if blocked). */ public File jar;
    /** Status. */ public Status status = Status.CONVERTED;
    /** Why it is blocked or skipped. */ public String reason = "";
    /** Entrypoints by kind: fabric main/client/server; forge/neoforge "mod" (class=modid) and "subscriber" (class|bus|dist). */
    public final Map<String, List<String>> entrypoints = new LinkedHashMap<String, List<String>>();
    /** Mixin configs: "name" or "name@client"/"name@server". */ public final List<String> mixins = new ArrayList<String>();
    /** Access widener / transformer resources in the converted jar. */ public final List<String> accessFiles = new ArrayList<String>();
    /** Required mod ids (original ids) that Keystone does not provide itself. */ public final List<String> depends = new ArrayList<String>();
    /** Extra ids the mod answers to (Fabric {@code provides}). */ public final List<String> provides = new ArrayList<String>();
    /** Loom {@code loom:injected_interfaces}: target class (as named in the jar) to the interfaces injected into it; transient. */ public final transient Map<String, List<String>> injectedInterfaces = new LinkedHashMap<String, List<String>>();
    /** Mixin targets that only exist in a patched (Forge/NeoForge) game; transient. */ public final transient Set<String> patchedTargets = new LinkedHashSet<String>();
    /** Things that may not work, for players. */ public final List<String> warnings = new ArrayList<String>();
    /** Unmappable references (class or member names), for the detailed report. */ public final List<String> unmappable = new ArrayList<String>();
    /** Nested mods/libraries converted along with this one. */ public final List<ConvertedMod> nested = new ArrayList<ConvertedMod>();
    /** True for libraries extracted from another jar. */ public boolean library;
    /** Authors and icon, for the Mods screen. */ public final List<String> authors = new ArrayList<String>(); public String icon;

    /** @return entrypoints of a kind (never null) */
    public List<String> entry(String kind) { List<String> l = entrypoints.get(kind); return l == null ? Collections.<String>emptyList() : l; }

    void addEntry(String kind, String v) { List<String> l = entrypoints.get(kind); if (l == null) entrypoints.put(kind, l = new ArrayList<String>()); l.add(v); }

    /** @return one line for logs and the report screen */
    public String summary() {
        String s = name + " " + version + " (" + loader + ", " + (builtFor.isEmpty() ? "" : "built for " + builtFor + ", ") + source.getName() + "): ";
        switch (status) {
            case CONVERTED: return s + "converted";
            case WARNINGS: return s + "converted with " + warnings.size() + " warning(s)";
            case SKIPPED: return s + "skipped: " + reason;
            default: return s + "BLOCKED: " + reason;
        }
    }

    Properties toProperties() {
        Properties p = new Properties();
        p.setProperty("loader", loader); p.setProperty("originalId", originalId); p.setProperty("id", id);
        p.setProperty("name", name); p.setProperty("version", version); p.setProperty("description", description);
        p.setProperty("builtFor", builtFor); p.setProperty("status", status.name()); p.setProperty("reason", reason);
        p.setProperty("library", String.valueOf(library));
        if (icon != null) p.setProperty("icon", icon);
        for (Map.Entry<String, List<String>> e : entrypoints.entrySet()) list(p, "entry." + e.getKey(), e.getValue());
        list(p, "mixins", mixins); list(p, "access", accessFiles); list(p, "depends", depends);
        list(p, "warnings", warnings); list(p, "unmappable", unmappable); list(p, "authors", authors);
        return p;
    }

    static ConvertedMod fromProperties(Properties p, File source, File jar) {
        ConvertedMod m = new ConvertedMod();
        m.loader = p.getProperty("loader"); m.originalId = p.getProperty("originalId"); m.id = p.getProperty("id");
        m.name = p.getProperty("name"); m.version = p.getProperty("version"); m.description = p.getProperty("description", "");
        m.builtFor = p.getProperty("builtFor", ""); m.status = Status.valueOf(p.getProperty("status")); m.reason = p.getProperty("reason", "");
        m.library = Boolean.parseBoolean(p.getProperty("library")); m.icon = p.getProperty("icon");
        m.source = source; m.jar = jar;
        for (String k : p.stringPropertyNames()) if (k.startsWith("entry.") && k.endsWith(".n")) {
            String kind = k.substring(6, k.length() - 2);
            m.entrypoints.put(kind, read(p, "entry." + kind));
        }
        m.mixins.addAll(read(p, "mixins")); m.accessFiles.addAll(read(p, "access")); m.depends.addAll(read(p, "depends"));
        m.warnings.addAll(read(p, "warnings")); m.unmappable.addAll(read(p, "unmappable")); m.authors.addAll(read(p, "authors"));
        return m;
    }

    private static void list(Properties p, String k, List<String> l) { p.setProperty(k + ".n", String.valueOf(l.size())); for (int i = 0; i < l.size(); i++) p.setProperty(k + "." + i, l.get(i)); }
    private static List<String> read(Properties p, String k) {
        List<String> l = new ArrayList<String>();
        int n = Integer.parseInt(p.getProperty(k + ".n", "0"));
        for (int i = 0; i < n; i++) l.add(p.getProperty(k + "." + i));
        return l;
    }
}
