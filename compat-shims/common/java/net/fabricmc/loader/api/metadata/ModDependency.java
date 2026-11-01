package net.fabricmc.loader.api.metadata;

import net.fabricmc.loader.api.Version;

/** A dependency declaration. */
public interface ModDependency {
    enum Kind { DEPENDS, RECOMMENDS, SUGGESTS, CONFLICTS, BREAKS }
    Kind getKind();
    String getModId();
    boolean matches(Version version);
}
