package net.neoforged.neoforge.network.handling;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
/** Context of a received payload. Keystone runs handlers on the main thread already. */
public interface IPayloadContext {
    Player player();
    PacketFlow flow();
    void reply(CustomPacketPayload payload);
    void disconnect(Component reason);
    default ConnectionProtocol protocol() { return ConnectionProtocol.PLAY; }
    default CompletableFuture<Void> enqueueWork(Runnable r) { r.run(); return CompletableFuture.completedFuture(null); }
    default <T> CompletableFuture<T> enqueueWork(Supplier<T> s) { return CompletableFuture.completedFuture(s.get()); }
    default void finishCurrentTask(net.minecraft.server.network.ConfigurationTask.Type type) {}
}
