package dev.keystone.api.worldgen;

import dev.keystone.api.Identifier;
import dev.keystone.api.data.GeneratedData;
import dev.keystone.api.entity.EntityCategory;

/**
 * Changes biomes without replacing their files: add or remove placed features (yours or vanilla's) and mob spawns
 * (any entity type). Call during mod init; changes apply to every world as it loads.
 * <pre>{@code
 * BiomeModifications.addFeature(BiomeSelector.of("minecraft:plains"), GenerationStep.UNDERGROUND_ORES, Identifier.parse("minecraft:ore_diamond"));
 * BiomeModifications.addSpawn(BiomeSelector.of("#minecraft:is_forest"), Identifier.parse("minecraft:fox"), EntityCategory.CREATURE, 8, 2, 4);
 * BiomeModifications.removeSpawn(BiomeSelector.all(), Identifier.parse("minecraft:bat"));
 * }</pre>
 */
public final class BiomeModifications {
    private BiomeModifications() {}

    /**
     * @param biomes where
     * @param step generation step
     * @param placedFeature placed feature id
     */
    public static void addFeature(BiomeSelector biomes, GenerationStep step, Identifier placedFeature) {
        GeneratedData.addBiomeModification(new BiomeModification(BiomeModification.Kind.ADD_FEATURE, req(biomes), step, placedFeature, null, 0, 0, 0));
    }
    /**
     * Removes a placed feature from every generation step.
     * @param biomes where
     * @param placedFeature placed feature id, e.g. {@code minecraft:ore_coal_upper}
     */
    public static void removeFeature(BiomeSelector biomes, Identifier placedFeature) {
        GeneratedData.addBiomeModification(new BiomeModification(BiomeModification.Kind.REMOVE_FEATURE, req(biomes), null, placedFeature, null, 0, 0, 0));
    }
    /**
     * @param biomes where
     * @param entityType entity type id (vanilla or modded)
     * @param category spawn category (sets the mob cap it counts against)
     * @param weight spawn weight (vanilla zombie: 95)
     * @param min minimum group size
     * @param max maximum group size
     */
    public static void addSpawn(BiomeSelector biomes, Identifier entityType, EntityCategory category, int weight, int min, int max) {
        if (weight < 1 || min < 1 || max < min) throw new IllegalArgumentException("bad spawn weight/group " + weight + " " + min + ".." + max);
        GeneratedData.addBiomeModification(new BiomeModification(BiomeModification.Kind.ADD_SPAWN, req(biomes), null, entityType, category, weight, min, max));
    }
    /**
     * @param biomes where
     * @param entityType entity type id whose natural spawns are removed
     */
    public static void removeSpawn(BiomeSelector biomes, Identifier entityType) {
        GeneratedData.addBiomeModification(new BiomeModification(BiomeModification.Kind.REMOVE_SPAWN, req(biomes), null, entityType, null, 0, 0, 0));
    }

    private static BiomeSelector req(BiomeSelector s) { if (s == null) throw new IllegalArgumentException("biome selector is required"); return s; }
}
