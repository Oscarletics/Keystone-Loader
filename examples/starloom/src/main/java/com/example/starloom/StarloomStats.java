package com.example.starloom;

import java.util.concurrent.atomic.AtomicInteger;

/** Counters updated by Starloom's event, menu, HUD, weave and key hooks. */
public final class StarloomStats {
    /** Client ticks seen by {@link StarloomClient}. */
    public static final AtomicInteger CLIENT_TICKS = new AtomicInteger();
    public static final AtomicInteger USE_ITEM = new AtomicInteger();
    public static final AtomicInteger BLOCK_INTERACT = new AtomicInteger();
    public static final AtomicInteger DAMAGE = new AtomicInteger();
    public static final AtomicInteger CHUNK_LOAD = new AtomicInteger();
    public static final AtomicInteger LOOM_TICKS = new AtomicInteger();
    /** Incremented when the star_loom container menu opens. */
    public static final AtomicInteger MENU_OPENED = new AtomicInteger();
    /** Incremented when {@code /starloom screen} is run. */
    public static final AtomicInteger SCREEN_COMMAND = new AtomicInteger();
    /** Incremented every client HUD frame by the Starloom overlay. */
    public static final AtomicInteger HUD_FRAMES = new AtomicInteger();
    /** Incremented when {@code /starloom weave} runs or the star needle is used. */
    public static final AtomicInteger WEAVE = new AtomicInteger();
    /** Incremented by the starblessed effect tick. */
    public static final AtomicInteger EFFECT_TICKS = new AtomicInteger();
    /** Incremented by the client J key binding. */
    public static final AtomicInteger KEY_PRESSES = new AtomicInteger();
    public static final AtomicInteger ENTITY_SPAWN = new AtomicInteger();
    public static final AtomicInteger MITE_TICKS = new AtomicInteger();
    /** Incremented by {@code /starloom data}. */
    public static final AtomicInteger DATA_CHECKS = new AtomicInteger();
    /** Melee hits with Star Edge (enchantment onHit hook). */
    public static final AtomicInteger EDGE_HITS = new AtomicInteger();
    /** Calls into {@code starloom:api} from other mods. */
    public static final AtomicInteger API_CALLS = new AtomicInteger();
    /** Inter-mod messages received. */
    public static final AtomicInteger MESSAGES = new AtomicInteger();
    /** Star Loom block entity renderer frames. */
    public static final AtomicInteger BER_FRAMES = new AtomicInteger();
    /** Star Mite entity render hook frames. */
    public static final AtomicInteger ENTITY_HOOK_FRAMES = new AtomicInteger();
    /** Star Needle item property reads. */
    public static final AtomicInteger PROPERTY_CALLS = new AtomicInteger();
    /** Star Circlet tint reads. */
    public static final AtomicInteger TINT_CALLS = new AtomicInteger();
    /** Star Ore block tint reads. */
    public static final AtomicInteger BLOCK_TINT_CALLS = new AtomicInteger();
    /** What {@code starloompy:api} answered (read by the smoke test). */
    public static volatile String peerAnswer;
    private StarloomStats() {}
}
