package net.fabricmc.fabric.api.client.networking.v1;

import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Client side of play-phase custom packets (Fabric API 0.92 channel style). */
public final class ClientPlayNetworking {
    private ClientPlayNetworking() {}
    /** Global receivers by channel. */
    public static final Map<ResourceLocation, PlayChannelHandler> RECEIVERS = new ConcurrentHashMap<>();

    public static boolean registerGlobalReceiver(ResourceLocation channel, PlayChannelHandler handler) { return RECEIVERS.putIfAbsent(channel, handler) == null; }
    public static boolean registerReceiver(ResourceLocation channel, PlayChannelHandler handler) { return registerGlobalReceiver(channel, handler); }
    public static PlayChannelHandler unregisterGlobalReceiver(ResourceLocation channel) { return RECEIVERS.remove(channel); }
    public static PlayChannelHandler unregisterReceiver(ResourceLocation channel) { return RECEIVERS.remove(channel); }
    public static Set<ResourceLocation> getGlobalReceivers() { return RECEIVERS.keySet(); }
    public static Set<ResourceLocation> getReceived() { return RECEIVERS.keySet(); }
    public static boolean canSend(ResourceLocation channel) { return Minecraft.getInstance().getConnection() != null; }
    public static PacketSender getSender() { return dev.keystone.compat.ClientVersionHooks.sender(); }
    public static void send(ResourceLocation channel, FriendlyByteBuf buf) {
        if (Minecraft.getInstance().getConnection() == null) throw new IllegalStateException("Cannot send packets when not in game!");
        Minecraft.getInstance().getConnection().send(new ServerboundCustomPayloadPacket(channel, buf));
    }

    @FunctionalInterface public interface PlayChannelHandler {
        void receive(Minecraft client, ClientPacketListener handler, FriendlyByteBuf buf, PacketSender responseSender);
    }
}
