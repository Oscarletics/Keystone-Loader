package net.fabricmc.loader.api;

import java.util.Optional;

/** A semantic version. */
public interface SemanticVersion extends Version {
    int COMPONENT_WILDCARD = Integer.MIN_VALUE;
    int getVersionComponentCount();
    int getVersionComponent(int pos);
    Optional<String> getPrereleaseKey();
    Optional<String> getBuildKey();
    boolean hasWildcard();
    static SemanticVersion parse(String s) throws VersionParsingException { return dev.keystone.compat.fabric.SimpleVersion.of(s); }
}
