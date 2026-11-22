package dev.keystone.compat.neoforge;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.*;

/** NeoForge payloads on top of Keystone's Fabric networking layer. */
public final class NeoNet {
    private static final Map<ResourceLocation, IPayloadHandler<?>> CONFIG_S2C = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, IPayloadHandler<?>> CONFIG_C2S = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, IPayloadHandler<?>> CLIENT_HANDLERS = new ConcurrentHashMap<>();

    private NeoNet() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends CustomPacketPayload> void toClient(CustomPacketPayload.Type<T> type, StreamCodec codec, IPayloadHandler<T> h) {
        if (!PayloadTypeRegistry.playS2C().has(type.id())) PayloadTypeRegistry.playS2C().register(type, codec);
        if (h != null) {
            //26x CLIENT_HANDLERS.put(type.id(), h);
            if (net.neoforged.fml.loading.FMLLoader.getDist().isClient()) NeoClient.receiver(type, h); // not26x
            //26x if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) NeoClient.receiver(type, h);
        }
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends CustomPacketPayload> void toServer(CustomPacketPayload.Type<T> type, StreamCodec codec, IPayloadHandler<T> h) {
        if (!PayloadTypeRegistry.playC2S().has(type.id())) PayloadTypeRegistry.playC2S().register(type, codec);
        if (h == null) return;
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> h.handle(payload, new IPayloadContext() {
            public Player player() { return ctx.player(); }
            public PacketFlow flow() { return PacketFlow.SERVERBOUND; }
            public void reply(CustomPacketPayload p) { ServerPlayNetworking.send(ctx.player(), p); }
            public void disconnect(Component r) { ctx.player().connection.disconnect(r); }
        }));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends CustomPacketPayload> void toClientConfig(CustomPacketPayload.Type<T> type, StreamCodec codec, IPayloadHandler<T> h) {
        if (!PayloadTypeRegistry.configurationS2C().has(type.id())) PayloadTypeRegistry.configurationS2C().register(type, codec);
        if (h != null) CONFIG_S2C.put(type.id(), h);
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends CustomPacketPayload> void toServerConfig(CustomPacketPayload.Type<T> type, StreamCodec codec, IPayloadHandler<T> h) {
        if (!PayloadTypeRegistry.configurationC2S().has(type.id())) PayloadTypeRegistry.configurationC2S().register(type, codec);
        if (h != null) CONFIG_C2S.put(type.id(), h);
    }

    /** Used by {@code RegisterClientPayloadHandlersEvent} (26.x): the client handler for an already-registered type. */
    public static <T extends CustomPacketPayload> void clientHandler(CustomPacketPayload.Type<T> type, IPayloadHandler<T> h) {
        CLIENT_HANDLERS.put(type.id(), h);
        if (PayloadTypeRegistry.configurationS2C().has(type.id())) CONFIG_S2C.put(type.id(), h);
        if (PayloadTypeRegistry.playS2C().has(type.id()) && net.neoforged.fml.loading.FMLLoader.getDist().isClient()) NeoClient.replaceReceiver(type, h); // not26x
        //26x if (PayloadTypeRegistry.playS2C().has(type.id()) && net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) NeoClient.replaceReceiver(type, h);
    }

    /** @return true if a configuration-phase handler consumed the payload */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean handleConfig(CustomPacketPayload payload, PacketFlow flow, Connection conn, Player player, Consumer<Runnable> exec) {
        IPayloadHandler h = (flow == PacketFlow.CLIENTBOUND ? CONFIG_S2C : CONFIG_C2S).get(payload.type().id());
        if (h == null) return false;
        h.handle(payload, context(flow, ConnectionProtocol.CONFIGURATION, conn, player, exec));
        return true;
    }

    private static IPayloadContext context(PacketFlow flow, ConnectionProtocol protocol, Connection conn, Player player, Consumer<Runnable> exec) {
        return new IPayloadContext() {
            public Player player() { return player; }
            public PacketFlow flow() { return flow; }
            public ConnectionProtocol protocol() { return protocol; }
            public void reply(CustomPacketPayload p) {
                if (flow == PacketFlow.CLIENTBOUND) conn.send(new ServerboundCustomPayloadPacket(p));
                else conn.send(new ClientboundCustomPayloadPacket(p));
            }
            public void disconnect(Component r) { conn.disconnect(r); }
            public CompletableFuture<Void> enqueueWork(Runnable r) {
                CompletableFuture<Void> f = new CompletableFuture<>();
                exec.accept(() -> {
                    try { r.run(); f.complete(null); }
                    catch (Throwable t) { f.completeExceptionally(t); }
                });
                return f;
            }
        };
    }

    public static void unsupported(CustomPacketPayload.Type<?> type) { dev.keystone.loader.KeystoneLoader.log("Compat: configuration-phase payload " + type.id() + " is not supported by Keystone and was ignored"); }
    public static void sendToServer(CustomPacketPayload p) { NeoClient.send(p); } // not26x
    //26x public static void sendToServer(CustomPacketPayload p) { NeoClient.send(p); }
}
