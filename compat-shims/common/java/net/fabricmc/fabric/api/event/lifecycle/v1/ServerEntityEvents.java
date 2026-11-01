package net.fabricmc.fabric.api.event.lifecycle.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/** Entity load/unload in server worlds. */
public final class ServerEntityEvents {
    private ServerEntityEvents() {}
    public static final Event<Load> ENTITY_LOAD = EventFactory.createArrayBacked(Load.class, cs -> (e, w) -> { for (Load c : cs) c.onLoad(e, w); });
    public static final Event<Unload> ENTITY_UNLOAD = EventFactory.createArrayBacked(Unload.class, cs -> (e, w) -> { for (Unload c : cs) c.onUnload(e, w); });
    @FunctionalInterface public interface Load { void onLoad(Entity entity, ServerLevel world); }
    @FunctionalInterface public interface Unload { void onUnload(Entity entity, ServerLevel world); }
}
