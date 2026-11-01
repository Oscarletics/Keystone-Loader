package dev.keystone.compat;

import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** 26.x parts of the Fabric compatibility layer (payload networking). */
public final class VersionHooks {
    private VersionHooks() {}

    static void playerJoin(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        ServerPlayConnectionEvents.INIT.invoker().onPlayInit(p.connection, s);
        ServerPlayConnectionEvents.JOIN.invoker().onPlayReady(p.connection, sender(p.connection), s);
    }

    static void playerLeave(ServerPlayer p) { if (p.connection != null) ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.level().getServer()); }

    /** @param h connection @return a sender for it */
    public static PacketSender sender(ServerGamePacketListenerImpl h) {
        return new PacketSender() {
            public Packet<?> createPacket(CustomPacketPayload payload) { return new ClientboundCustomPayloadPacket(payload); }
            public void sendPacket(Packet<?> packet, PacketSendListener cb) { h.send(packet); }
            public void disconnect(Component reason) { h.disconnect(reason); }
        };
    }

    /** Keystone's unknown-payload codec hook: Fabric payload types. @param id channel @return codec or null */
    public static StreamCodec<?, ?> codec(Identifier id) { return PayloadTypeRegistry.ALL.get(id); }

    /** @return true if a Fabric receiver took the payload */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean serverPayload(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.PlayPayloadHandler h = ServerPlayNetworking.RECEIVERS.get(payload.type().id());
        if (h == null) return false;
        MinecraftServer server = player.level().getServer();
        ServerPlayNetworking.Context ctx = new ServerPlayNetworking.Context() {
            public MinecraftServer server() { return server; }
            public ServerPlayer player() { return player; }
            public PacketSender responseSender() { return sender(player.connection); }
        };
        server.execute(() -> h.receive(payload, ctx));
        return true;
    }
    /** Fabric's UseItemCallback (26.x InteractionResult form); @return non-null to cancel vanilla with that result */
    static net.minecraft.world.InteractionResult useItemCallback(ServerPlayer p, net.minecraft.world.level.Level w, net.minecraft.world.item.ItemStack stack, net.minecraft.world.InteractionHand h) {
        net.minecraft.world.InteractionResult r = net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.invoker().interact(p, w, h);
        return r == net.minecraft.world.InteractionResult.PASS ? null : r;
    }
}
