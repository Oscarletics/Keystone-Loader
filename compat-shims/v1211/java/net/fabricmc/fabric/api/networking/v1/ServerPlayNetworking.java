package net.fabricmc.fabric.api.networking.v1;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientCommonPacketListener;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Server side of play-phase custom payloads. */
public final class ServerPlayNetworking {
    private ServerPlayNetworking() {}
    /** Global receivers by channel. */
    public static final Map<ResourceLocation, PlayPayloadHandler<?>> RECEIVERS = new ConcurrentHashMap<>();

    public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(CustomPacketPayload.Type<T> type, PlayPayloadHandler<T> handler) {
        return RECEIVERS.putIfAbsent(type.id(), handler) == null;
    }
    public static PlayPayloadHandler<?> unregisterGlobalReceiver(ResourceLocation id) { return RECEIVERS.remove(id); }
    public static Set<ResourceLocation> getGlobalReceivers() { return RECEIVERS.keySet(); }
    public static <T extends CustomPacketPayload> boolean registerReceiver(net.minecraft.server.network.ServerGamePacketListenerImpl h, CustomPacketPayload.Type<T> type, PlayPayloadHandler<T> handler) { return registerGlobalReceiver(type, handler); }

    /** Keystone cannot see which channels a client accepts; true if the payload type is registered. */
    public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) { return PayloadTypeRegistry.playS2C().has(type.id()); }
    public static boolean canSend(ServerPlayer player, ResourceLocation id) { return PayloadTypeRegistry.playS2C().has(id); }
    public static Packet<ClientCommonPacketListener> createS2CPacket(CustomPacketPayload payload) { return new ClientboundCustomPayloadPacket(payload); }
    public static PacketSender getSender(ServerPlayer player) { return dev.keystone.compat.VersionHooks.sender(player.connection); }
    public static void send(ServerPlayer player, CustomPacketPayload payload) { if (player.connection != null) player.connection.send(createS2CPacket(payload)); }

    @FunctionalInterface public interface PlayPayloadHandler<T extends CustomPacketPayload> { void receive(T payload, Context context); }

    public interface Context {
        MinecraftServer server();
        ServerPlayer player();
        PacketSender responseSender();
    }
}
