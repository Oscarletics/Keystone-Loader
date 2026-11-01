package dev.keystone.api.block;

/** Version-independent description of a new block. Create with {@link #builder()}. */
public final class BlockDefinition {
    /** Broad material class; adapters map it to sounds, tool and map colour. */
    public enum Material { /** */ STONE, /** */ WOOD, /** */ GLASS, /** */ METAL, /** */ PLANT, /** */ SOIL }
    private final Material material; private final float hardness, resistance; private final int light; private final boolean withItem, requiresTool;
    private BlockDefinition(Builder b) { material = b.material; hardness = b.hardness; resistance = b.resistance; light = b.light; withItem = b.withItem; requiresTool = b.requiresTool; }
    /**
     * @return a builder with stone defaults
     */
    public static Builder builder() { return new Builder(); }
    /**
     * @return material
     */ public Material material() { return material; }
    /**
     * @return hardness
     */ public float hardness() { return hardness; }
    /**
     * @return blast resistance
     */ public float resistance() { return resistance; }
    /**
     * @return light level 0-15
     */ public int light() { return light; }
    /**
     * @return whether a matching block item is registered
     */ public boolean withItem() { return withItem; }
    /**
     * @return whether the correct tool is needed for drops
     */ public boolean requiresTool() { return requiresTool; }

    /** Builder. */
    public static final class Builder {
        private Material material = Material.STONE; private float hardness = 1.5f, resistance = 6f; private int light; private boolean withItem, requiresTool;
        private Builder() {}
        /**
         * @param m material
         * @return this
         */ public Builder material(Material m) { material = m; return this; }
        /**
         * @param h hardness (resistance defaults to the same)
         * @return this
         */ public Builder strength(float h) { hardness = h; resistance = h; return this; }
        /**
         * @param h hardness
         * @param r resistance
         * @return this
         */ public Builder strength(float h, float r) { hardness = h; resistance = r; return this; }
        /**
         * @param level 0-15
         * @return this
         */
        public Builder light(int level) { if (level < 0 || level > 15) throw new IllegalArgumentException("light must be 0-15"); light = level; return this; }
        /**
         * @return this, also registering a block item
         */ public Builder withItem() { withItem = true; return this; }
        /**
         * @return this
         */ public Builder requiresTool() { requiresTool = true; return this; }
        /**
         * @return the definition
         */ public BlockDefinition build() { return new BlockDefinition(this); }
    }
}
