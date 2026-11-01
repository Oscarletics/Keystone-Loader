package net.fabricmc.fabric.api.event.lifecycle.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** World load/unload (Keystone fires LOAD once the server has started and UNLOAD while it stops). */
public final class ServerWorldEvents {
    private ServerWorldEvents() {}
    public static final Event<Load> LOAD = EventFactory.createArrayBacked(Load.class, cs -> (s, w) -> { for (Load c : cs) c.onWorldLoad(s, w); });
    public static final Event<Unload> UNLOAD = EventFactory.createArrayBacked(Unload.class, cs -> (s, w) -> { for (Unload c : cs) c.onWorldUnload(s, w); });
    @FunctionalInterface public interface Load { void onWorldLoad(MinecraftServer server, ServerLevel world); }
    @FunctionalInterface public interface Unload { void onWorldUnload(MinecraftServer server, ServerLevel world); }
}
