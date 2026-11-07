package dev.keystone.compat;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 1.21.1 client parts of the Fabric compatibility layer. */
public final class ClientVersionHooks {
    private ClientVersionHooks() {}
    /** Keystone HUD overlay hook, set by the adapter. */
    public static volatile java.util.function.BiConsumer<GuiGraphics, Float> hud;
    /** Forge/NeoForge overlay hook, set by that runtime. */
    public static volatile java.util.function.BiConsumer<GuiGraphics, Float> loaderHud;

    public static PacketSender sender() {
        return new PacketSender() {
            public Packet<?> createPacket(CustomPacketPayload payload) { return new ServerboundCustomPayloadPacket(payload); }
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

    public static void hud(GuiGraphics g, DeltaTracker t) {
        HudRenderCallback.EVENT.invoker().onHudRender(g, t);
        java.util.function.BiConsumer<GuiGraphics, Float> k = hud;
        if (k != null) k.accept(g, t.getGameTimeDeltaPartialTick(false));
        k = loaderHud;
        if (k != null) k.accept(g, t.getGameTimeDeltaPartialTick(false));
    }

    /** @return true if a Fabric receiver took the payload */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean clientPayload(CustomPacketPayload payload) {
        ClientPlayNetworking.PlayPayloadHandler h = ClientPlayNetworking.RECEIVERS.get(payload.type().id());
        if (h == null) return false;
        Minecraft mc = Minecraft.getInstance();
        Runnable run = () -> {
            LocalPlayer p = mc.player;
            h.receive(payload, new ClientPlayNetworking.Context() {
                public Minecraft client() { return mc; }
                public LocalPlayer player() { return p; }
                public PacketSender responseSender() { return sender(); }
            });
        };
        // Vanilla already moved the packet to the client thread: run now, in packet order (as Fabric API does).
        // Re-queuing made payloads run after packets that followed them (menu data arrived after its open-screen).
        if (mc.isSameThread()) run.run(); else mc.execute(run);
        return true;
    }
}
