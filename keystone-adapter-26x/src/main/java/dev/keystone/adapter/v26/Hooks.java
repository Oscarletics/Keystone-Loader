package dev.keystone.adapter.v26;

import dev.keystone.api.command.Commands;
import dev.keystone.api.event.LifecycleEvents;
import dev.keystone.api.event.SimpleEventBus;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.server.MinecraftServer;

import java.util.LinkedHashMap;
import java.util.Map;

/** Static entry points called from code injected into Minecraft by {@link ServerTransformer}. */
public final class Hooks {
    static final SimpleEventBus EVENTS = new SimpleEventBus();
    static final Map<String, Commands.CommandExecutor> COMMANDS = new LinkedHashMap<>();
    private static boolean started;

    private Hooks() {}

    /**
     * Injected at the head of {@code DedicatedServer.initServer()}.
     * @param server the server
     */
    public static void onServerInit(MinecraftServer server) {
        KeystoneLoader.log("26.x adapter: initServer hook reached; initializing mods");
        KeystoneLoader.initMods(m -> { Runtime26.currentMod = m.id(); return new Context26(m); });
        Runtime26.currentMod = "minecraft";
        KeystoneLoader.log("Recorded registrations: " + Runtime26.ITEMS.pending.size() + " item(s) " + Runtime26.ITEMS.pending.keySet()
                + ", " + Runtime26.BLOCKS.pending.size() + " block(s) " + Runtime26.BLOCKS.pending.keySet() + ", commands " + COMMANDS.keySet());
    }

    /**
     * Injected at the head of {@code MinecraftServer.tickServer(...)}.
     * @param server the server
     */
    public static void onServerTick(MinecraftServer server) {
        if (!started) {
            started = true;
            EVENTS.post(LifecycleEvents.SERVER_STARTED, new LifecycleEvents.ServerStarted() {});
            KeystoneLoader.log("Server started on tick " + server.getTickCount() + " with " + KeystoneLoader.mods().size() + " Keystone mod(s)");
            if (Boolean.getBoolean("keystone.stopAfterStart")) {
                KeystoneLoader.log("Smoke test: stopping server");
                server.halt(false);
            }
        }
        final long t = server.getTickCount();
        EVENTS.post(LifecycleEvents.SERVER_TICK, () -> t);
    }
}
