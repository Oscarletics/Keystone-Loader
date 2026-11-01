package dev.keystone.manifest;

import java.util.*;

/** Parsed {@code keystone.mod.json}. Immutable. */
public final class ModManifest {
    final int schema; final String id, version, name, license, api, side, origin, mcVersion;
    final List<String> authors, modules; final Map<String, String> entrypoints, depends, optional;
    final List<DirectModule> direct;
    String description, icon, mixins;

    List<String> provides = java.util.Collections.emptyList();

    /** @return other mod ids this mod also answers to as a dependency (e.g. a converted Fabric mod's {@code provides}) */
    public List<String> provides() { return provides; }

    ModManifest(int schema, String id, String version, String name, String license, String api, String side,
                String origin, String mcVersion, List<String> authors, List<String> modules,
                Map<String, String> entrypoints, Map<String, String> depends, Map<String, String> optional, List<DirectModule> direct) {
        this.schema = schema; this.id = id; this.version = version; this.name = name; this.license = license; this.api = api;
        this.side = side; this.origin = origin; this.mcVersion = mcVersion;
        this.authors = Collections.unmodifiableList(authors); this.modules = Collections.unmodifiableList(modules);
        this.entrypoints = Collections.unmodifiableMap(entrypoints); this.depends = Collections.unmodifiableMap(depends);
        this.optional = Collections.unmodifiableMap(optional); this.direct = Collections.unmodifiableList(direct);
    }
    /** @return schema version */ public int schema() { return schema; }
    /** @return mod id */ public String id() { return id; }
    /** @return mod version */ public String version() { return version; }
    /** @return display name (defaults to id) */ public String name() { return name; }
    /** @return one-line description or null */ public String description() { return description; }
    /** @return path of a square PNG icon inside the jar, or null */ public String icon() { return icon; }
    /** @return Mixin config (jar resource) applied on every supported version, or null */ public String mixins() { return mixins; }
    /** @return licence or null */ public String license() { return license; }
    /** @return required API range */ public String api() { return api; }
    /** @return client, server or both */ public String side() { return side; }
    /** @return "keystone" for native mods, or "forge"/"neoforge"/"fabric" for converted ones */ public String origin() { return origin; }
    /** @return pinned game version for converted mods, else null */ public String mcVersion() { return mcVersion; }
    /** @return authors */ public List<String> authors() { return authors; }
    /** @return API modules used */ public List<String> modules() { return modules; }
    /** @return entrypoints by kind (main, client, python) */ public Map<String, String> entrypoints() { return entrypoints; }
    /** @return required dependencies: mod id to range */ public Map<String, String> depends() { return depends; }
    /** @return optional dependencies */ public Map<String, String> optional() { return optional; }
    /** @return direct-access modules */ public List<DirectModule> direct() { return direct; }
    /** @return true if the mod is API-only, i.e. fully cross-version */ public boolean isPureApi() { return direct.isEmpty() && mcVersion == null; }
}
