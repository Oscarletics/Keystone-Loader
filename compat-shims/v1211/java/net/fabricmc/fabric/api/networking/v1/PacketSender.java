package net.fabricmc.fabric.api.networking.v1;

import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sends packets to the other side of a connection. */
public interface PacketSender {
    Packet<?> createPacket(CustomPacketPayload payload);
    default void sendPacket(CustomPacketPayload payload) { sendPacket(createPacket(payload)); }
    default void sendPacket(CustomPacketPayload payload, PacketSendListener callback) { sendPacket(createPacket(payload), callback); }
    default void sendPacket(Packet<?> packet) { sendPacket(packet, null); }
    void sendPacket(Packet<?> packet, PacketSendListener callback);
    void disconnect(Component reason);
}
