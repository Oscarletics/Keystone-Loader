package org.apache.maven.artifact.versioning;

public class DefaultArtifactVersion implements ArtifactVersion {
    private final String v; private final int[] n = new int[3];
    public DefaultArtifactVersion(String version) {
        v = version;
        String[] p = version.split("[.\\-+]");
        for (int i = 0; i < 3 && i < p.length; i++) try { n[i] = Integer.parseInt(p[i]); } catch (NumberFormatException e) { break; }
    }
    public int getMajorVersion() { return n[0]; }
    public int getMinorVersion() { return n[1]; }
    public int getIncrementalVersion() { return n[2]; }
    public int compareTo(ArtifactVersion o) {
        int c = Integer.compare(getMajorVersion(), o.getMajorVersion()); if (c != 0) return c;
        c = Integer.compare(getMinorVersion(), o.getMinorVersion()); if (c != 0) return c;
        return Integer.compare(getIncrementalVersion(), o.getIncrementalVersion());
    }
    @Override public String toString() { return v; }
    @Override public boolean equals(Object o) { return o instanceof ArtifactVersion && o.toString().equals(v); }
    @Override public int hashCode() { return v.hashCode(); }
}
