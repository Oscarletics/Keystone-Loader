package net.fabricmc.fabric.api.client.networking.v1;

import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Client side of play-phase custom payloads. */
public final class ClientPlayNetworking {
    private ClientPlayNetworking() {}
    /** Global receivers by channel. */
    public static final Map<ResourceLocation, PlayPayloadHandler<?>> RECEIVERS = new ConcurrentHashMap<>();

    public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(CustomPacketPayload.Type<T> type, PlayPayloadHandler<T> handler) { return RECEIVERS.putIfAbsent(type.id(), handler) == null; }
    public static <T extends CustomPacketPayload> boolean registerReceiver(CustomPacketPayload.Type<T> type, PlayPayloadHandler<T> handler) { return registerGlobalReceiver(type, handler); }
    public static PlayPayloadHandler<?> unregisterGlobalReceiver(ResourceLocation id) { return RECEIVERS.remove(id); }
    public static PlayPayloadHandler<?> unregisterReceiver(ResourceLocation id) { return RECEIVERS.remove(id); }
    public static Set<ResourceLocation> getGlobalReceivers() { return RECEIVERS.keySet(); }
    public static Set<ResourceLocation> getReceived() { return RECEIVERS.keySet(); }
    public static boolean canSend(CustomPacketPayload.Type<?> type) { return Minecraft.getInstance().getConnection() != null && PayloadTypeRegistry.playC2S().has(type.id()); }
    public static boolean canSend(ResourceLocation id) { return Minecraft.getInstance().getConnection() != null && PayloadTypeRegistry.playC2S().has(id); }
    public static PacketSender getSender() { return dev.keystone.compat.ClientVersionHooks.sender(); }
    public static void send(CustomPacketPayload payload) {
        if (Minecraft.getInstance().getConnection() == null) throw new IllegalStateException("Cannot send packets when not in game!");
        Minecraft.getInstance().getConnection().send(new ServerboundCustomPayloadPacket(payload));
    }

    @FunctionalInterface public interface PlayPayloadHandler<T extends CustomPacketPayload> { void receive(T payload, Context context); }

    public interface Context {
        Minecraft client();
        LocalPlayer player();
        PacketSender responseSender();
    }
}
