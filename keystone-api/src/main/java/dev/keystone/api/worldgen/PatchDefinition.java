package dev.keystone.api.worldgen;

import dev.keystone.api.data.GeneratedData;

/**
 * A patch of a block scattered on the surface (flowers, bushes, rocks); see {@link Worldgen#patch}.
 * <pre>{@code
 * PatchDefinition.builder().block("glowberries:glow_lamp").onlyOn("minecraft:grass_block").tries(16).rarity(4).build()
 * }</pre>
 */
public final class PatchDefinition {
    private final String block, onlyOn;
    private final int tries, xzSpread, ySpread, rarity;
    private final BiomeSelector biomes;

    private PatchDefinition(Builder b) {
        block = b.block; onlyOn = b.onlyOn; tries = b.tries; xzSpread = b.xz; ySpread = b.y; rarity = b.rarity;
        biomes = b.biomes != null ? b.biomes : BiomeSelector.overworld();
    }
    /** @return a builder */ public static Builder builder() { return new Builder(); }
    /** @return the placed block */ public String block() { return block; }
    /** @return the block it must stand on, or null for any solid ground */ public String onlyOn() { return onlyOn; }
    /** @return placement attempts per patch */ public int tries() { return tries; }
    /** @return horizontal spread */ public int xzSpread() { return xzSpread; }
    /** @return vertical spread */ public int ySpread() { return ySpread; }
    /** @return one patch every this many chunks on average (1 = every chunk) */ public int rarity() { return rarity; }
    /** @return where it generates */ public BiomeSelector biomes() { return biomes; }

    /** Builder. */
    public static final class Builder {
        private String block, onlyOn; private int tries = 32, xz = 7, y = 3, rarity = 1; private BiomeSelector biomes;
        private Builder() {}
        /** @param id the block to place @return this */ public Builder block(String id) { block = GeneratedData.itemId(id); return this; }
        /** @param id the block below must be this @return this */ public Builder onlyOn(String id) { onlyOn = GeneratedData.itemId(id); return this; }
        /** @param n attempts per patch (1 to 256) @return this */ public Builder tries(int n) { if (n < 1 || n > 256) throw new IllegalArgumentException("tries is 1-256"); tries = n; return this; }
        /** @param xz horizontal spread (0 to 16) @param y vertical spread (0 to 16) @return this */ public Builder spread(int xz, int y) { if (xz < 0 || xz > 16 || y < 0 || y > 16) throw new IllegalArgumentException("spread is 0-16"); this.xz = xz; this.y = y; return this; }
        /** @param chunks one patch per this many chunks (1 or more) @return this */ public Builder rarity(int chunks) { if (chunks < 1) throw new IllegalArgumentException("rarity is at least 1"); rarity = chunks; return this; }
        /** @param s where it generates (default: overworld) @return this */ public Builder biomes(BiomeSelector s) { biomes = s; return this; }
        /** @return the definition */ public PatchDefinition build() { if (block == null) throw new IllegalStateException("a patch needs a block"); return new PatchDefinition(this); }
    }
}
