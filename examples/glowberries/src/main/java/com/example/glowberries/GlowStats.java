package com.example.glowberries;

import java.util.concurrent.atomic.AtomicInteger;

/** Counters updated by the example Mixin. */
public final class GlowStats {
    /** Server ticks seen by {@code ServerTickMixin}. */
    public static final AtomicInteger SERVER_TICKS = new AtomicInteger();
    private GlowStats() {}
}
