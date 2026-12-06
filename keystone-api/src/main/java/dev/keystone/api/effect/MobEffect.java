package dev.keystone.api.effect;

import dev.keystone.api.Identifier;

/** A registered mob effect (potion effect). */
public interface MobEffect {
    /**
     * @return effect id, e.g. {@code glowberries:glow_boost}
     */
    Identifier id();
}
