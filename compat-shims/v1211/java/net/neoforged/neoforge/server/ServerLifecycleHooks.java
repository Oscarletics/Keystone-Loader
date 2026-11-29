package net.neoforged.neoforge.server;

import net.minecraft.server.MinecraftServer;

/** NeoForge's server lifecycle helpers: the running server. The other members are stubs. */
@dev.keystone.compat.StubRest
public class ServerLifecycleHooks {
    /** @return the running server, or null */
    public static MinecraftServer getCurrentServer() { return dev.keystone.compat.GameHooks.server(); }
}
