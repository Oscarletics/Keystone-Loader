package net.neoforged.neoforge.common.extensions;

import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** Common packet listener extensions. Remaining members are filled in as stubs. */
@dev.keystone.compat.StubRest
public interface ICommonPacketListener extends PacketListener {
    void send(Packet<?> packet);
    void send(CustomPacketPayload payload);
    void disconnect(Component reason);
    Connection getConnection();
    default boolean hasChannel(Identifier id) { return NetworkRegistry.hasChannel(this, id); }
    default boolean hasChannel(CustomPacketPayload.Type<?> type) { return hasChannel(type.id()); }
    default boolean hasChannel(CustomPacketPayload payload) { return hasChannel(payload.type()); }
}
