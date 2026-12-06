package dev.keystone.api.worldgen;

import dev.keystone.api.Identifier;
import dev.keystone.api.entity.EntityCategory;

/** One change to biomes, recorded by {@link BiomeModifications} and applied by the adapter when a world loads. */
public final class BiomeModification {
    /** What changes. */
    public enum Kind { /** */ ADD_FEATURE, /** */ REMOVE_FEATURE, /** */ ADD_SPAWN, /** */ REMOVE_SPAWN }
    private final Kind kind; private final BiomeSelector biomes; private final GenerationStep step; private final Identifier target;
    private final EntityCategory category; private final int weight, min, max;

    BiomeModification(Kind kind, BiomeSelector biomes, GenerationStep step, Identifier target, EntityCategory category, int weight, int min, int max) {
        this.kind = kind; this.biomes = biomes; this.step = step; this.target = target; this.category = category; this.weight = weight; this.min = min; this.max = max;
    }
    /** @return the change */ public Kind kind() { return kind; }
    /** @return affected biomes */ public BiomeSelector biomes() { return biomes; }
    /** @return generation step (features; null on remove = every step) */ public GenerationStep step() { return step; }
    /** @return placed feature id or entity type id */ public Identifier target() { return target; }
    /** @return spawn category (spawns) */ public EntityCategory category() { return category; }
    /** @return spawn weight */ public int weight() { return weight; }
    /** @return minimum group size */ public int min() { return min; }
    /** @return maximum group size */ public int max() { return max; }
}
