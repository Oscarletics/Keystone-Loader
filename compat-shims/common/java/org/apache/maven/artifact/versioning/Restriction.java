package org.apache.maven.artifact.versioning;

/** One interval of a {@link VersionRange}; a null bound is open-ended. Keystone's own implementation of Maven's shape. */
public class Restriction {
    public static final Restriction EVERYTHING = new Restriction(null, false, null, false);
    private final ArtifactVersion lower, upper; private final boolean lowerInclusive, upperInclusive;
    public Restriction(ArtifactVersion lower, boolean lowerInclusive, ArtifactVersion upper, boolean upperInclusive) {
        this.lower = lower; this.lowerInclusive = lowerInclusive; this.upper = upper; this.upperInclusive = upperInclusive;
    }
    public ArtifactVersion getLowerBound() { return lower; }
    public boolean isLowerBoundInclusive() { return lowerInclusive; }
    public ArtifactVersion getUpperBound() { return upper; }
    public boolean isUpperBoundInclusive() { return upperInclusive; }
    public boolean containsVersion(ArtifactVersion v) {
        if (lower != null) { int c = lower.compareTo(v); if (c > 0 || (c == 0 && !lowerInclusive)) return false; }
        if (upper != null) { int c = upper.compareTo(v); if (c < 0 || (c == 0 && !upperInclusive)) return false; }
        return true;
    }
    @Override public String toString() {
        if (lower != null && upper != null && lowerInclusive && upperInclusive && lower.toString().equals(upper.toString())) return "[" + lower + "]";
        return (lowerInclusive ? "[" : "(") + (lower == null ? "" : lower) + "," + (upper == null ? "" : upper) + (upperInclusive ? "]" : ")");
    }
}
