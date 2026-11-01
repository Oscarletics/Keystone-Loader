package net.neoforged.neoforge.event.server;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.Event;
public abstract class ServerLifecycleEvent extends Event {
    protected final MinecraftServer server;
    protected ServerLifecycleEvent(MinecraftServer s) { server = s; }
    public MinecraftServer getServer() { return server; }
}
