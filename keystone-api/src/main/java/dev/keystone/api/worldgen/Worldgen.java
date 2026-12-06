package dev.keystone.api.worldgen;

import dev.keystone.api.Identifier;
import dev.keystone.api.data.GeneratedData;
import dev.keystone.api.spi.KeystoneRuntime;
import dev.keystone.api.world.BlockPos;
import dev.keystone.api.world.World;

/**
 * World generation: ores, surface patches and raw features, added to biomes, plus placing any feature on demand.
 * Call the registration methods during mod init.
 * <pre>{@code
 * Worldgen.ore(ctx.id("glow_ore"), OreDefinition.builder().block("glowberries:glow_lamp").veinSize(5).veinsPerChunk(6).height(0, 64).build());
 * Worldgen.patch(ctx.id("glow_patch"), PatchDefinition.builder().block("glowberries:glow_lamp").onlyOn("minecraft:grass_block").rarity(8).build());
 * Worldgen.place(world, Identifier.parse("glowberries:glow_ore"), pos);
 * }</pre>
 */
public final class Worldgen {
    private Worldgen() {}

    /**
     * Registers an ore and adds it to its biomes (step {@link GenerationStep#UNDERGROUND_ORES}).
     * @param id feature id
     * @param ore the ore
     */
    public static void ore(Identifier id, OreDefinition ore) {
        GeneratedData.addFeature(new FeatureEntry(id, ore, null, null, null));
        BiomeModifications.addFeature(ore.biomes(), GenerationStep.UNDERGROUND_ORES, id);
    }

    /**
     * Registers a surface patch and adds it to its biomes (step {@link GenerationStep#VEGETAL_DECORATION}).
     * @param id feature id
     * @param patch the patch
     */
    public static void patch(Identifier id, PatchDefinition patch) {
        GeneratedData.addFeature(new FeatureEntry(id, null, patch, null, null));
        BiomeModifications.addFeature(patch.biomes(), GenerationStep.VEGETAL_DECORATION, id);
    }

    /**
     * Registers a feature from raw JSON in the running game's format, optionally adding it to biomes.
     * @param id feature id
     * @param featureJson configured feature ({@code worldgen/configured_feature}, 26.3: {@code worldgen/feature}), or null to only add a placed feature of an existing one
     * @param placedJson placed feature ({@code worldgen/placed_feature})
     * @param step generation step, or null to not add it to biomes
     * @param biomes biomes, or null to not add it to biomes
     */
    public static void feature(Identifier id, String featureJson, String placedJson, GenerationStep step, BiomeSelector biomes) {
        if (placedJson == null) throw new IllegalArgumentException("placedJson is required");
        GeneratedData.addFeature(new FeatureEntry(id, null, null, featureJson, placedJson));
        if (step != null && biomes != null) BiomeModifications.addFeature(biomes, step, id);
    }

    /**
     * Places a placed feature (yours or vanilla's, e.g. {@code minecraft:ore_iron_upper} or a tree) at a position now,
     * ignoring biome filters. Server side.
     * @param world a server world
     * @param placedFeature placed feature id
     * @param pos origin (ore and patch features spread from the chunk-corner of this column)
     * @return whether anything was placed
     */
    public static boolean place(World world, Identifier placedFeature, BlockPos pos) { return KeystoneRuntime.get().placeFeature(world, placedFeature, pos); }

    /**
     * @param world a world
     * @param pos a position
     * @return the biome id there
     */
    public static Identifier biomeAt(World world, BlockPos pos) { return KeystoneRuntime.get().biomeAt(world, pos); }
}
