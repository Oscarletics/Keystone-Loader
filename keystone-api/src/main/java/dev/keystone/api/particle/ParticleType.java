package dev.keystone.api.particle;

import dev.keystone.api.Identifier;

/** A registered particle type (vanilla or custom). */
public interface ParticleType {
    /**
     * @return particle id, e.g. {@code glowberries:glow_spark} or {@code minecraft:happy_villager}
     */
    Identifier id();
}
