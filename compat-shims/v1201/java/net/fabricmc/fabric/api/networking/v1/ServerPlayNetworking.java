package net.fabricmc.fabric.api.networking.v1;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Server side of play-phase custom packets (Fabric API 0.92 channel style). Handlers run on the network thread, as in Fabric. */
public final class ServerPlayNetworking {
    private ServerPlayNetworking() {}
    /** Global receivers by channel. */
    public static final Map<ResourceLocation, PlayChannelHandler> RECEIVERS = new ConcurrentHashMap<>();

    public static boolean registerGlobalReceiver(ResourceLocation channel, PlayChannelHandler handler) { return RECEIVERS.putIfAbsent(channel, handler) == null; }
    public static PlayChannelHandler unregisterGlobalReceiver(ResourceLocation channel) { return RECEIVERS.remove(channel); }
    public static Set<ResourceLocation> getGlobalReceivers() { return RECEIVERS.keySet(); }
    public static boolean registerReceiver(ServerGamePacketListenerImpl h, ResourceLocation channel, PlayChannelHandler handler) { return registerGlobalReceiver(channel, handler); }
    /** Keystone cannot see which channels a client accepts; returns true while the player is connected. */
    public static boolean canSend(ServerPlayer player, ResourceLocation channel) { return player.connection != null; }
    public static Packet<?> createS2CPacket(ResourceLocation channel, FriendlyByteBuf buf) { return new ClientboundCustomPayloadPacket(channel, buf); }
    public static PacketSender getSender(ServerPlayer player) { return dev.keystone.compat.VersionHooks.sender(player.connection); }
    public static void send(ServerPlayer player, ResourceLocation channel, FriendlyByteBuf buf) { if (player.connection != null) player.connection.send(createS2CPacket(channel, buf)); }

    @FunctionalInterface public interface PlayChannelHandler {
        void receive(MinecraftServer server, ServerPlayer player, ServerGamePacketListenerImpl handler, FriendlyByteBuf buf, PacketSender responseSender);
    }
}
