package com.example.glowberries;

import java.util.concurrent.atomic.AtomicInteger;

/** Counters updated by the example Mixin and by Stage 1–3 event, menu, HUD, equipment and key hooks. */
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
    /** Incremented when the glow_jar container menu opens. */
    public static final AtomicInteger MENU_OPENED = new AtomicInteger();
    /** Incremented when {@code /glow screen} is run. */
    public static final AtomicInteger SCREEN_COMMAND = new AtomicInteger();
    /** Incremented every client HUD frame by the Glow Berries overlay. */
    public static final AtomicInteger HUD_FRAMES = new AtomicInteger();
    /** Incremented when {@code /glow fx} runs or the glow blade is used. */
    public static final AtomicInteger FX = new AtomicInteger();
    /** Incremented by the glow_boost effect tick. */
    public static final AtomicInteger EFFECT_TICKS = new AtomicInteger();
    /** Incremented by the client G key binding. */
    public static final AtomicInteger KEY_PRESSES = new AtomicInteger();
    /** Incremented when a glow_mite is spawned. */
    public static final AtomicInteger ENTITY_SPAWN = new AtomicInteger();
    /** Incremented each server tick of a glow_mite. */
    public static final AtomicInteger MITE_TICKS = new AtomicInteger();
    /** Incremented by {@code /glow data}. */
    public static final AtomicInteger DATA_CHECKS = new AtomicInteger();
    private GlowStats() {}
}
