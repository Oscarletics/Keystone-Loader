package dev.keystone.api.worldgen;

import dev.keystone.api.Identifier;

/** A feature registered through {@link Worldgen} (read by the loader when it writes the generated data pack). */
public final class FeatureEntry {
    private final Identifier id; private final OreDefinition ore; private final PatchDefinition patch;
    private final String featureJson, placedJson;

    FeatureEntry(Identifier id, OreDefinition ore, PatchDefinition patch, String featureJson, String placedJson) {
        this.id = id; this.ore = ore; this.patch = patch; this.featureJson = featureJson; this.placedJson = placedJson;
    }
    /** @return the feature id (configured and placed feature share it) */ public Identifier id() { return id; }
    /** @return the ore, or null */ public OreDefinition ore() { return ore; }
    /** @return the patch, or null */ public PatchDefinition patch() { return patch; }
    /** @return raw configured-feature JSON, or null */ public String featureJson() { return featureJson; }
    /** @return raw placed-feature JSON, or null */ public String placedJson() { return placedJson; }
}
