package net.minecraftforge.forgespi.language;

import org.apache.maven.artifact.versioning.ArtifactVersion;
/** Mod metadata. */
public interface IModInfo {
    String getModId();
    String getDisplayName();
    String getDescription();
    ArtifactVersion getVersion();
    default String getNamespace() { return getModId(); }
    default java.util.Optional<String> getLogoFile() { return java.util.Optional.empty(); }
    default java.util.Map<String, Object> getModProperties() { return java.util.Collections.emptyMap(); }
    default java.util.Optional<java.net.URL> getModURL() { return java.util.Optional.empty(); }
    default IModFileInfo getOwningFile() { return null; }
}
