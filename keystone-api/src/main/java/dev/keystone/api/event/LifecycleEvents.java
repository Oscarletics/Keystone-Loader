package dev.keystone.api.event;

import dev.keystone.api.Identifier;

/** Game lifecycle events. */
public final class LifecycleEvents {
    private LifecycleEvents() {}
    /** Fired every server tick, after the world tick. */
    public static final EventKey<ServerTick> SERVER_TICK = EventKey.of(Identifier.of("keystone", "server/tick"), ServerTick.class);
    /** Fired once the server has started and worlds are loaded. */
    public static final EventKey<ServerStarted> SERVER_STARTED = EventKey.of(Identifier.of("keystone", "server/started"), ServerStarted.class);
    /** Fired every client tick (game client only). @since 0.1.0 */
    public static final EventKey<ClientTick> CLIENT_TICK = EventKey.of(Identifier.of("keystone", "client/tick"), ClientTick.class);

    /** Server tick. */
    public interface ServerTick extends Event { /** @return ticks since start */ long tick(); }
    /** Server start. */
    public interface ServerStarted extends Event {}
    /** Client tick. */
    public interface ClientTick extends Event { /** @return ticks since the client started */ long tick(); }
}
