package dev.keystone.compat.neoforge;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.*;

/** Client-only NeoForge pieces (only loaded on the client). */
final class NeoClient {
    private NeoClient() {}
    static <T extends CustomPacketPayload> void receiver(CustomPacketPayload.Type<T> type, IPayloadHandler<T> h) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> h.handle(payload, new IPayloadContext() {
            public Player player() { return ctx.player(); }
            public PacketFlow flow() { return PacketFlow.CLIENTBOUND; }
            public void reply(CustomPacketPayload p) { ClientPlayNetworking.send(p); }
            public void disconnect(Component r) { if (Minecraft.getInstance().getConnection() != null) Minecraft.getInstance().getConnection().getConnection().disconnect(r); }
        }));
    }
    static <T extends CustomPacketPayload> void replaceReceiver(CustomPacketPayload.Type<T> type, IPayloadHandler<T> h) {
        ClientPlayNetworking.unregisterGlobalReceiver(type.id());
        receiver(type, h);
    }
    static void send(CustomPacketPayload p) { ClientPlayNetworking.send(p); }
}
