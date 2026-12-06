package dev.keystone.adapter.v1201;

import dev.keystone.api.Identifier;
import dev.keystone.api.client.render.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/** Registered rendering hooks; free of client classes so dedicated servers can load it. */
public final class RenderHooks1201 {
    private RenderHooks1201() {}
    static final Map<Identifier, BlockEntityRenderer> BLOCK_ENTITY = new ConcurrentHashMap<>();
    static final Map<Identifier, List<EntityRenderHook>> ENTITY = new ConcurrentHashMap<>();
    static final Map<Identifier, ItemProperty> ITEM_PROPERTIES = new ConcurrentHashMap<>();
    static final Map<Identifier, ItemTint> ITEM_TINTS = new ConcurrentHashMap<>();
    static final Map<Identifier, BlockTint> BLOCK_TINTS = new ConcurrentHashMap<>();
    static final Map<Identifier, RenderLayer> LAYERS = new ConcurrentHashMap<>();
    /** Counters read by the client smoke test. */
    public static final AtomicInteger BER_FRAMES = new AtomicInteger(), ENTITY_FRAMES = new AtomicInteger(), PROPERTY_CALLS = new AtomicInteger(),
            TINT_CALLS = new AtomicInteger(), BLOCK_TINT_CALLS = new AtomicInteger(), OPS_REPLAYED = new AtomicInteger();
    static volatile boolean clientReady;

    static void entity(Identifier type, EntityRenderHook hook) { ENTITY.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(hook); }
    static void changed() { if (clientReady && Context1201.SIDE == dev.keystone.api.Side.CLIENT) ClientSide.apply(); }

    /** Keeps client classes out of the server. */
    static final class ClientSide { static void apply() { Render1201.apply(); } }
}
