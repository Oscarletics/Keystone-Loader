package org.apache.maven.artifact.versioning;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Maven-style version ranges as NeoForge/Forge mods use them ({@code [1.2,2)}, {@code [1.0]}, {@code (,3.0]},
 * comma-separated unions, or a bare recommended version that matches anything). Keystone's own implementation.
 */
public class VersionRange {
    private final ArtifactVersion recommended; private final List<Restriction> restrictions;
    private VersionRange(ArtifactVersion recommended, List<Restriction> restrictions) { this.recommended = recommended; this.restrictions = restrictions; }

    public static VersionRange createFromVersion(String version) {
        return new VersionRange(new DefaultArtifactVersion(version), Collections.singletonList(Restriction.EVERYTHING));
    }

    public static VersionRange createFromVersionSpec(String spec) throws InvalidVersionSpecificationException {
        if (spec == null) return null;
        String s = spec.trim();
        if (s.isEmpty() || (s.charAt(0) != '[' && s.charAt(0) != '(')) {
            if (s.contains("[") || s.contains("(") || s.contains("]") || s.contains(")")) throw new InvalidVersionSpecificationException("Invalid version range " + spec);
            return createFromVersion(s);
        }
        List<Restriction> rs = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            char open = s.charAt(i);
            if (open == ',' || Character.isWhitespace(open)) { i++; continue; }
            if (open != '[' && open != '(') throw new InvalidVersionSpecificationException("Invalid version range " + spec);
            int close = -1;
            for (int j = i + 1; j < s.length(); j++) if (s.charAt(j) == ']' || s.charAt(j) == ')') { close = j; break; }
            if (close < 0) throw new InvalidVersionSpecificationException("Unbounded range " + spec);
            String inner = s.substring(i + 1, close).trim();
            boolean li = open == '[', ui = s.charAt(close) == ']';
            int comma = inner.indexOf(',');
            if (comma < 0) {
                if (!li || !ui) throw new InvalidVersionSpecificationException("Single version must be in [] in " + spec);
                ArtifactVersion v = new DefaultArtifactVersion(inner);
                rs.add(new Restriction(v, true, v, true));
            } else {
                String lo = inner.substring(0, comma).trim(), hi = inner.substring(comma + 1).trim();
                if (hi.contains(",")) throw new InvalidVersionSpecificationException("Too many commas in " + spec);
                ArtifactVersion l = lo.isEmpty() ? null : new DefaultArtifactVersion(lo), h = hi.isEmpty() ? null : new DefaultArtifactVersion(hi);
                if (l != null && h != null && l.compareTo(h) > 0) throw new InvalidVersionSpecificationException("Lower bound above upper bound in " + spec);
                rs.add(new Restriction(l, li && l != null, h, ui && h != null));
            }
            i = close + 1;
        }
        return new VersionRange(null, rs);
    }

    public boolean containsVersion(ArtifactVersion v) {
        for (Restriction r : restrictions) if (r.containsVersion(v)) return true;
        return false;
    }
    public boolean hasRestrictions() { return !restrictions.isEmpty() && recommended == null; }
    public ArtifactVersion getRecommendedVersion() { return recommended; }
    public List<Restriction> getRestrictions() { return restrictions; }
    public ArtifactVersion matchVersion(List<ArtifactVersion> versions) {
        ArtifactVersion best = null;
        for (ArtifactVersion v : versions) if (containsVersion(v) && (best == null || v.compareTo(best) > 0)) best = v;
        return best;
    }
    @Override public String toString() {
        if (recommended != null) return recommended.toString();
        StringBuilder b = new StringBuilder();
        for (Restriction r : restrictions) b.append(b.length() == 0 ? "" : ",").append(r);
        return b.toString();
    }
}
