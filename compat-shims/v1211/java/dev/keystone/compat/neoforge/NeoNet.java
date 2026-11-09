package dev.keystone.compat.neoforge;

import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.*;
/** NeoForge payloads on top of Keystone's Fabric networking layer. */
public final class NeoNet {
    private NeoNet() {}
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends CustomPacketPayload> void toClient(CustomPacketPayload.Type<T> type, StreamCodec codec, IPayloadHandler<T> h) {
        if (!PayloadTypeRegistry.playS2C().has(type.id())) PayloadTypeRegistry.playS2C().register(type, codec);
        if (h != null && net.neoforged.fml.loading.FMLLoader.getDist().isClient()) NeoClient.receiver(type, h); // not26x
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
    public static void unsupported(CustomPacketPayload.Type<?> type) { dev.keystone.loader.KeystoneLoader.log("Compat: configuration-phase payload " + type.id() + " is not supported by Keystone and was ignored"); }
    public static void sendToServer(CustomPacketPayload p) { NeoClient.send(p); } // not26x
    //26x public static void sendToServer(CustomPacketPayload p) { throw new UnsupportedOperationException("NeoForge client networking is not ported to 26.x yet"); }
}
