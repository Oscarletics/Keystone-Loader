package net.fabricmc.fabric.api.networking.v1;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;

/** Sends packets to the other side of a connection. */
public interface PacketSender {
    Packet<?> createPacket(ResourceLocation channelName, FriendlyByteBuf buf);
    default void sendPacket(ResourceLocation channelName, FriendlyByteBuf buf) { sendPacket(createPacket(channelName, buf)); }
    default void sendPacket(ResourceLocation channelName, FriendlyByteBuf buf, PacketSendListener callback) { sendPacket(createPacket(channelName, buf), callback); }
    default void sendPacket(Packet<?> packet) { sendPacket(packet, null); }
    void sendPacket(Packet<?> packet, PacketSendListener callback);
    default void disconnect(Component reason) {}
}
