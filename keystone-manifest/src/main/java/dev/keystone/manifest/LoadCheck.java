package dev.keystone.manifest;

import java.util.*;

/**
 * Decides whether a parsed mod can load on a given game version and adapter, producing the
 * player-facing messages described in docs/MOD_FORMAT.md.
 */
public final class LoadCheck {
    /** Outcome for one mod. */
    public static final class Outcome {
        private final List<Problem> problems; private final List<DirectModule> activeDirect;
        Outcome(List<Problem> p, List<DirectModule> d) { problems = Collections.unmodifiableList(p); activeDirect = Collections.unmodifiableList(d); }
        /** @return problems found */ public List<Problem> problems() { return problems; }
        /** @return direct modules that will load */ public List<DirectModule> activeDirect() { return activeDirect; }
        /** @return whether the mod can load */
        public boolean canLoad() { for (Problem p : problems) if (p.severity() == Problem.Severity.ERROR) return false; return true; }
    }

    private LoadCheck() {}

    /**
     * @param m the mod
     * @param gameVersion running game version, e.g. {@code 1.20.1}
     * @param apiVersion API version the adapter implements
     * @param adapterModules API modules the adapter provides
     * @param installed other installed mods: id to version
     * @return outcome
     */
    public static Outcome check(ModManifest m, String gameVersion, String apiVersion, Set<String> adapterModules, Map<String, String> installed) {
        List<Problem> out = new ArrayList<Problem>();
        String who = m.name() + " (" + m.id() + ")";
        if (m.mcVersion() != null && !Version.parse(m.mcVersion()).equals(Version.parse(gameVersion)))
            out.add(ManifestParser.err("mcVersion", who + " was converted from a " + m.origin() + " mod for Minecraft " + m.mcVersion()
                    + " and only runs on that version, not " + gameVersion + "."));
        if (!VersionRange.parse(m.api()).contains(apiVersion))
            out.add(ManifestParser.err("api", who + " needs Keystone API " + m.api() + ", but this loader provides " + apiVersion + ". Update "
                    + (Version.parse(apiVersion).compareTo(Version.parse(lowerBoundGuess(m.api()))) < 0 ? "Keystone." : "the mod.")));
        for (String mod : m.modules())
            if (!adapterModules.contains(mod))
                out.add(ManifestParser.err("modules", who + " uses the '" + mod + "' API module, which is not available on Minecraft " + gameVersion + " yet."));
        for (Map.Entry<String, String> d : m.depends().entrySet()) {
            String have = installed.get(d.getKey());
            if (have == null) out.add(ManifestParser.err("depends." + d.getKey(), who + " needs " + d.getKey() + " " + d.getValue() + ", which is not installed."));
            else if (!VersionRange.parse(d.getValue()).contains(have))
                out.add(ManifestParser.err("depends." + d.getKey(), who + " needs " + d.getKey() + " " + d.getValue() + ", but " + have + " is installed."));
        }
        List<DirectModule> active = new ArrayList<DirectModule>();
        boolean anyRequired = false, requiredMatched = false;
        List<String> ranges = new ArrayList<String>();
        for (DirectModule d : m.direct()) {
            if (d.appliesTo(gameVersion)) { active.add(d); if (d.required()) requiredMatched = true; }
            if (d.required()) { anyRequired = true; ranges.add(d.versions()); }
        }
        if (anyRequired && !requiredMatched)
            out.add(ManifestParser.err("direct", who + " is not supported on Minecraft " + gameVersion
                    + ": its version-specific code only targets " + String.join(", ", ranges) + "."));
        else if (!m.direct().isEmpty() && active.isEmpty())
            out.add(ManifestParser.warn("direct", who + " has no version-specific code for Minecraft " + gameVersion + "; some optional features will be off."));
        return new Outcome(out, active);
    }

    private static String lowerBoundGuess(String range) {
        for (String tok : range.split("[\\s|]+")) if (tok.startsWith(">=")) return tok.substring(2);
        return "0";
    }
}
