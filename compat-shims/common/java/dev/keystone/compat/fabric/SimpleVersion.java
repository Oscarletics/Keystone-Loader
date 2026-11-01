package dev.keystone.compat.fabric;

import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;

import java.util.Optional;

/** Version parsing good enough for mods comparing versions. */
public final class SimpleVersion implements SemanticVersion {
    private final String raw; private final int[] parts; private final String pre, build;

    private SimpleVersion(String raw) {
        this.raw = raw;
        String core = raw; String b = null, p = null;
        int plus = core.indexOf('+'); if (plus >= 0) { b = core.substring(plus + 1); core = core.substring(0, plus); }
        int dash = core.indexOf('-'); if (dash >= 0) { p = core.substring(dash + 1); core = core.substring(0, dash); }
        String[] s = core.split("\\.");
        int[] n = new int[s.length];
        for (int i = 0; i < s.length; i++) try { n[i] = s[i].equals("x") || s[i].equals("*") ? COMPONENT_WILDCARD : Integer.parseInt(s[i]); } catch (NumberFormatException e) { n[i] = 0; }
        parts = n; pre = p; build = b;
    }

    /** @param s text @return version */
    public static SimpleVersion of(String s) { return new SimpleVersion(s == null ? "0" : s.trim()); }

    @Override public String getFriendlyString() { return raw; }
    @Override public int getVersionComponentCount() { return parts.length; }
    @Override public int getVersionComponent(int pos) { return pos < parts.length ? parts[pos] : 0; }
    @Override public Optional<String> getPrereleaseKey() { return Optional.ofNullable(pre); }
    @Override public Optional<String> getBuildKey() { return Optional.ofNullable(build); }
    @Override public boolean hasWildcard() { for (int p : parts) if (p == COMPONENT_WILDCARD) return true; return false; }
    @Override public int compareTo(Version o) {
        if (!(o instanceof SimpleVersion)) return raw.compareTo(o.getFriendlyString());
        SimpleVersion v = (SimpleVersion) o;
        for (int i = 0; i < Math.max(parts.length, v.parts.length); i++) {
            int a = getVersionComponent(i), b = v.getVersionComponent(i);
            if (a != b) return Integer.compare(a, b);
        }
        if (pre == null) return v.pre == null ? 0 : 1;
        return v.pre == null ? -1 : pre.compareTo(v.pre);
    }
    @Override public boolean equals(Object o) { return o instanceof Version && compareTo((Version) o) == 0; }
    @Override public int hashCode() { return raw.hashCode(); }
    @Override public String toString() { return raw; }
}
