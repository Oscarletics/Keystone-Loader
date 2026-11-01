package org.apache.maven.artifact.versioning;

/** Minimal stand-in for Maven's version type (NeoForge/Forge mod info returns it). */
public interface ArtifactVersion extends Comparable<ArtifactVersion> {
    int getMajorVersion(); int getMinorVersion(); int getIncrementalVersion();
    default int getBuildNumber() { return 0; }
    default String getQualifier() { return null; }
}
