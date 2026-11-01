package net.minecraftforge.event.server;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.eventbus.api.Event;
public abstract class ServerLifecycleEvent extends Event {
    protected final MinecraftServer server;
    protected ServerLifecycleEvent(MinecraftServer s) { server = s; }
    public MinecraftServer getServer() { return server; }
}
