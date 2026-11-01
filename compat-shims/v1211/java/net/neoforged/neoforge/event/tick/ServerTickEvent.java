package net.neoforged.neoforge.event.tick;

import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.Event;
public abstract class ServerTickEvent extends Event {
    private final MinecraftServer server;
    protected ServerTickEvent(MinecraftServer s) { server = s; }
    public MinecraftServer getServer() { return server; }
    public boolean hasTime() { return true; }
    public static class Pre extends ServerTickEvent { public Pre(MinecraftServer s) { super(s); } }
    public static class Post extends ServerTickEvent { public Post(MinecraftServer s) { super(s); } }
}
