package dev.keystone.api.effect;

/** Version-independent description of a custom mob effect. Experimental. */
public final class MobEffectDefinition {
    private final int color; private final boolean beneficial; private final EffectTick onTick;
    private MobEffectDefinition(Builder b) { color = b.color; beneficial = b.beneficial; onTick = b.onTick; }
    /**
     * @return builder
     */ public static Builder builder() { return new Builder(); }
    /**
     * @return RGB colour (no alpha)
     */ public int color() { return color; }
    /**
     * @return true if this is a beneficial (positive) effect
     */ public boolean beneficial() { return beneficial; }
    /**
     * @return tick callback, or null
     */ public EffectTick onTick() { return onTick; }
    /** Builder. */
    public static final class Builder {
        private int color = 0xFFFFFF; private boolean beneficial = true; private EffectTick onTick;
        private Builder() {}
        /**
         * @param rgb 0xRRGGBB
         * @return this
         */
        public Builder color(int rgb) { color = rgb & 0xFFFFFF; return this; }
        /**
         * @param beneficial beneficial vs harmful
         * @return this
         */
        public Builder beneficial(boolean beneficial) { this.beneficial = beneficial; return this; }
        /**
         * @param tick called when the effect ticks (every tick while active)
         * @return this
         */
        public Builder onTick(EffectTick tick) { onTick = tick; return this; }
        /**
         * @return definition
         */ public MobEffectDefinition build() { return new MobEffectDefinition(this); }
    }
}
