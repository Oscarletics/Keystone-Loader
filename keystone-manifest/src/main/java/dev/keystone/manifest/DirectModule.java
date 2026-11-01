package dev.keystone.manifest;

/** A {@code direct} block: code that uses Minecraft classes on specific game versions. */
public final class DirectModule {
    private final String versions; private final String entry; private final String mixins; private final boolean required;
    /**
     * @param versions version range text
     * @param entry entry class
     * @param mixins mixin config path or null
     * @param required whether the mod is unusable without it
     */
    public DirectModule(String versions, String entry, String mixins, boolean required) {
        this.versions = versions; this.entry = entry; this.mixins = mixins; this.required = required;
    }
    /** @return range text */ public String versions() { return versions; }
    /** @return entry class */ public String entry() { return entry; }
    /** @return mixin config or null */ public String mixins() { return mixins; }
    /** @return whether required */ public boolean required() { return required; }
    /**
     * @param gameVersion running game version
     * @return whether this module should load
     */
    public boolean appliesTo(String gameVersion) { return VersionRange.parse(versions).contains(gameVersion); }
}
