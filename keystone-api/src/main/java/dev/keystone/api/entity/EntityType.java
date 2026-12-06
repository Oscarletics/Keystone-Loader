package dev.keystone.api.entity;

import dev.keystone.api.Identifier;

/** A registered entity type (a mob, a projectile, or another entity kind). */
public interface EntityType {
    /**
     * @return registry id, e.g. {@code glowberries:glow_mite}
     */
    Identifier id();
}
