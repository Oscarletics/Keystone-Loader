package dev.keystone.compat;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** 1.20.1 parts of the Fabric compatibility layer (channel networking). */
public final class VersionHooks {
    private VersionHooks() {}

    static void playerJoin(ServerPlayer p) {
        MinecraftServer s = p.server;
        ServerPlayConnectionEvents.INIT.invoker().onPlayInit(p.connection, s);
        ServerPlayConnectionEvents.JOIN.invoker().onPlayReady(p.connection, sender(p.connection), s);
    }

    static void playerLeave(ServerPlayer p) { if (p.connection != null) ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.server); }

    /** @param h connection @return a sender for it */
    public static PacketSender sender(ServerGamePacketListenerImpl h) {
        return new PacketSender() {
            public Packet<?> createPacket(ResourceLocation id, FriendlyByteBuf buf) { return new ClientboundCustomPayloadPacket(id, buf); }
            public void sendPacket(Packet<?> packet, PacketSendListener cb) { h.send(packet, cb); }
            public void disconnect(Component reason) { h.disconnect(reason); }
        };
    }

    /** @return true if a Fabric receiver took the packet (run on the network thread, as Fabric does) */
    public static boolean serverPayload(ServerPlayer player, ResourceLocation id, FriendlyByteBuf data) {
        ServerPlayNetworking.PlayChannelHandler h = ServerPlayNetworking.RECEIVERS.get(id);
        if (h == null) return false;
        h.receive(player.server, player, player.connection, PacketByteBufs.slice(data), sender(player.connection));
        return true;
    }
    /** Fabric's UseItemCallback (InteractionResultHolder form); @return non-null to cancel vanilla with that result */
    static net.minecraft.world.InteractionResult useItemCallback(ServerPlayer p, net.minecraft.world.level.Level w, net.minecraft.world.item.ItemStack stack, net.minecraft.world.InteractionHand h) {
        net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> r = net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.invoker().interact(p, w, h);
        if (r.getResult() == net.minecraft.world.InteractionResult.PASS) return null;
        if (r.getObject() != stack && !r.getObject().isEmpty()) p.setItemInHand(h, r.getObject());
        return r.getResult();
    }
}
