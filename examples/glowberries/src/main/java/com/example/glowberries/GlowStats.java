package com.example.glowberries;

import java.util.concurrent.atomic.AtomicInteger;

/** Counters updated by the example Mixin and by Stage 1 event / block-entity hooks. */
public final class GlowStats {
    /** Server ticks seen by {@code ServerTickMixin}. */
    public static final AtomicInteger SERVER_TICKS = new AtomicInteger();
    /** Client ticks seen by {@link GlowBerriesClient}. */
    public static final AtomicInteger CLIENT_TICKS = new AtomicInteger();
    public static final AtomicInteger USE_ITEM = new AtomicInteger();
    public static final AtomicInteger BLOCK_INTERACT = new AtomicInteger();
    public static final AtomicInteger DAMAGE = new AtomicInteger();
    public static final AtomicInteger CHUNK_LOAD = new AtomicInteger();
    public static final AtomicInteger JAR_TICKS = new AtomicInteger();
    private GlowStats() {}
}
