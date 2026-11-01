package net.minecraftforge.network;

import java.util.concurrent.*;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;
public class NetworkEvent extends Event {
    /** Handling context of one message. */
    public static class Context {
        private final NetworkDirection dir; private final ServerPlayer sender; private final Executor exec; private final Connection conn; private boolean handled;
        public Context(NetworkDirection dir, ServerPlayer sender, Executor exec, Connection conn) { this.dir = dir; this.sender = sender; this.exec = exec; this.conn = conn; }
        public NetworkDirection getDirection() { return dir; }
        public ServerPlayer getSender() { return sender; }
        public Connection getNetworkManager() { return conn; }
        public CompletableFuture<Void> enqueueWork(Runnable r) { return CompletableFuture.runAsync(r, exec); }
        public void setPacketHandled(boolean h) { handled = h; }
        public boolean getPacketHandled() { return handled; }
    }
}
