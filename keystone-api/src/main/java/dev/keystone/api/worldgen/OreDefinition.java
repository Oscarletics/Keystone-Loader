package dev.keystone.api.worldgen;

import dev.keystone.api.data.GeneratedData;

/**
 * An ore vein feature; see {@link Worldgen#ore}.
 * <pre>{@code
 * OreDefinition.builder().block("glowberries:glow_ore").deepslateBlock("glowberries:deepslate_glow_ore")
 *     .veinSize(6).veinsPerChunk(8).height(-32, 64).build()
 * }</pre>
 */
public final class OreDefinition {
    /** Which stone the ore replaces. */
    public enum Target {
        /** stone, granite, diorite, andesite ({@code #minecraft:stone_ore_replaceables}) */ STONE,
        /** deepslate and tuff */ DEEPSLATE,
        /** netherrack */ NETHERRACK,
        /** end stone */ END_STONE
    }
    private final String block, deepslateBlock;
    private final Target target;
    private final int veinSize, veinsPerChunk, minY, maxY;
    private final boolean triangle;
    private final float discardOnAir;
    private final BiomeSelector biomes;

    private OreDefinition(Builder b) {
        block = b.block; deepslateBlock = b.deepslateBlock; target = b.target; veinSize = b.veinSize; veinsPerChunk = b.veinsPerChunk;
        minY = b.minY; maxY = b.maxY; triangle = b.triangle; discardOnAir = b.discardOnAir;
        biomes = b.biomes != null ? b.biomes : target == Target.NETHERRACK ? BiomeSelector.nether() : target == Target.END_STONE ? BiomeSelector.end() : BiomeSelector.overworld();
    }
    /** @return a builder */ public static Builder builder() { return new Builder(); }
    /** @return ore block id */ public String block() { return block; }
    /** @return deepslate variant id (replaces deepslate when the target is STONE), or null */ public String deepslateBlock() { return deepslateBlock; }
    /** @return what is replaced */ public Target target() { return target; }
    /** @return blocks per vein (vanilla iron: 9) */ public int veinSize() { return veinSize; }
    /** @return veins tried per chunk */ public int veinsPerChunk() { return veinsPerChunk; }
    /** @return lowest Y */ public int minY() { return minY; }
    /** @return highest Y */ public int maxY() { return maxY; }
    /** @return whether veins cluster in the middle of the range (trapezoid) instead of spreading evenly */ public boolean triangle() { return triangle; }
    /** @return chance (0 to 1) that a block touching air is skipped */ public float discardOnAirChance() { return discardOnAir; }
    /** @return where it generates */ public BiomeSelector biomes() { return biomes; }

    /** Builder. */
    public static final class Builder {
        private String block, deepslateBlock; private Target target = Target.STONE;
        private int veinSize = 8, veinsPerChunk = 8, minY = -64, maxY = 64; private boolean triangle; private float discardOnAir;
        private BiomeSelector biomes;
        private Builder() {}
        /** @param id ore block @return this */ public Builder block(String id) { block = GeneratedData.itemId(id); return this; }
        /** @param id deepslate variant (STONE target only) @return this */ public Builder deepslateBlock(String id) { deepslateBlock = GeneratedData.itemId(id); return this; }
        /** @param t what the ore replaces @return this */ public Builder target(Target t) { target = t; return this; }
        /** @param size blocks per vein (1 to 64) @return this */ public Builder veinSize(int size) { if (size < 1 || size > 64) throw new IllegalArgumentException("vein size is 1-64"); veinSize = size; return this; }
        /** @param n veins per chunk (1 to 256) @return this */ public Builder veinsPerChunk(int n) { if (n < 1 || n > 256) throw new IllegalArgumentException("veins per chunk is 1-256"); veinsPerChunk = n; return this; }
        /** @param min lowest Y @param max highest Y @return this */ public Builder height(int min, int max) { if (max < min) throw new IllegalArgumentException("max Y below min Y"); minY = min; maxY = max; return this; }
        /** Cluster veins around the middle of the height range. @return this */ public Builder triangle() { triangle = true; return this; }
        /** @param chance 0 to 1 @return this */ public Builder discardOnAirChance(float chance) { discardOnAir = chance; return this; }
        /** @param s where it generates (default: the target's dimension) @return this */ public Builder biomes(BiomeSelector s) { biomes = s; return this; }
        /** @return the definition */ public OreDefinition build() { if (block == null) throw new IllegalStateException("an ore needs a block"); return new OreDefinition(this); }
    }
}
