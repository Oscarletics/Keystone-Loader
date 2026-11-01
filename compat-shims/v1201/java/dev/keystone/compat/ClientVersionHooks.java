package dev.keystone.compat;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;

/** 1.20.1 client parts of the Fabric compatibility layer. */
public final class ClientVersionHooks {
    private ClientVersionHooks() {}
    /** Keystone HUD overlay hook, set by the adapter. */
    public static volatile java.util.function.BiConsumer<GuiGraphics, Float> hud;
    /** Forge/NeoForge overlay hook, set by that runtime. */
    public static volatile java.util.function.BiConsumer<GuiGraphics, Float> loaderHud;

    public static PacketSender sender() {
        return new PacketSender() {
            public Packet<?> createPacket(ResourceLocation id, FriendlyByteBuf buf) { return new ServerboundCustomPayloadPacket(id, buf); }
            public void sendPacket(Packet<?> packet, PacketSendListener cb) { ClientPacketListener c = Minecraft.getInstance().getConnection(); if (c != null) c.send(packet); }
            public void disconnect(Component reason) { ClientPacketListener c = Minecraft.getInstance().getConnection(); if (c != null) c.getConnection().disconnect(reason); }
        };
    }

    public static void joined(ClientPacketListener h) {
        Minecraft mc = Minecraft.getInstance();
        ClientPlayConnectionEvents.INIT.invoker().onPlayInit(h, mc);
        ClientPlayConnectionEvents.JOIN.invoker().onPlayReady(h, sender(), mc);
        GameHooks.loader.clientLogin();
    }

    public static void hud(GuiGraphics g, float partialTick) {
        HudRenderCallback.EVENT.invoker().onHudRender(g, partialTick);
        java.util.function.BiConsumer<GuiGraphics, Float> k = hud;
        if (k != null) k.accept(g, partialTick);
        k = loaderHud;
        if (k != null) k.accept(g, partialTick);
    }

    /** @return true if a Fabric receiver took the packet (network thread, as in Fabric) */
    public static boolean clientPayload(ClientPacketListener listener, ResourceLocation id, FriendlyByteBuf data) {
        ClientPlayNetworking.PlayChannelHandler h = ClientPlayNetworking.RECEIVERS.get(id);
        if (h == null) return false;
        h.receive(Minecraft.getInstance(), listener, PacketByteBufs.slice(data), sender());
        return true;
    }
}
