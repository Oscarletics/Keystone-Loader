package dev.keystone.api.block;

/** Version-independent description of a block entity type attached to a block. */
public final class BlockEntityDefinition {
    private final boolean ticking;
    private final TickHandler onTick;
    private BlockEntityDefinition(Builder b) { ticking = b.ticking; onTick = b.onTick; }
    /**
     * @return a builder
     */
    public static Builder builder() { return new Builder(); }
    /**
     * @return whether the block entity ticks
     */
    public boolean ticking() { return ticking; }
    /**
     * @return tick handler, or {@code null}
     */
    public TickHandler onTick() { return onTick; }

    /** Called each tick when {@link #ticking()} is true. */
    @FunctionalInterface
    public interface TickHandler {
        /**
         * @param entity the block entity
         */
        void tick(BlockEntity entity);
    }

    /** Builder. */
    public static final class Builder {
        private boolean ticking;
        private TickHandler onTick;
        private Builder() {}
        /**
         * @param handler tick callback (implies ticking)
         * @return this
         */
        public Builder ticking(TickHandler handler) { ticking = true; onTick = handler; return this; }
        /**
         * @return this, ticking with no default handler (mods can still tick via events later)
         */
        public Builder ticking() { ticking = true; return this; }
        /**
         * @return the definition
         */
        public BlockEntityDefinition build() { return new BlockEntityDefinition(this); }
    }
}
