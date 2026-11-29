package dev.keystone.compat.neoforge;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client-side members NeoForge patches into vanilla classes (see Patched / PatchedMembers). */
public final class ClientPatched {
    private ClientPatched() {}

    /** NeoForge Screen.getMinecraft(): the client that owns the screen. */
    public static net.minecraft.client.Minecraft screenMinecraft(net.minecraft.client.gui.screens.Screen s) {
        return net.minecraft.client.Minecraft.getInstance();
    }

    public static void send(net.minecraft.client.multiplayer.ClientPacketListener l, CustomPacketPayload p) {
        l.send(new ServerboundCustomPayloadPacket(p));
    }
    public static void send(net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl l, CustomPacketPayload p) {
        l.send(new ServerboundCustomPayloadPacket(p));
    }
    public static boolean hasChannel(net.minecraft.client.multiplayer.ClientPacketListener l, Object payloadOrId) { return true; }
    public static boolean hasChannel(net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl l, Object payloadOrId) { return true; }

    /** NeoForge KeyMapping constructors that take a conflict context and optional modifier. */
    public static KeyMapping keyMapping(String name, Object ctx, com.mojang.blaze3d.platform.InputConstants.Type type, int key, KeyMapping.Category category) {
        return ext(new KeyMapping(name, type, key, category), ctx, null);
    }
    public static KeyMapping keyMapping(String name, Object ctx, Object mod, com.mojang.blaze3d.platform.InputConstants.Type type, int key, KeyMapping.Category category) {
        return ext(new KeyMapping(name, type, key, category), ctx, mod);
    }
    public static KeyMapping keyMapping(String name, Object ctx, com.mojang.blaze3d.platform.InputConstants.Key key, KeyMapping.Category category) {
        return ext(new KeyMapping(name, key.getType(), key.getValue(), category), ctx, null);
    }
    public static KeyMapping keyMapping(String name, Object ctx, Object mod, com.mojang.blaze3d.platform.InputConstants.Key key, KeyMapping.Category category) {
        return ext(new KeyMapping(name, key.getType(), key.getValue(), category), ctx, mod);
    }
    private static KeyMapping ext(KeyMapping k, Object ctx, Object mod) {
        if (k instanceof KeyMappingExt e) {
            if (ctx instanceof net.neoforged.neoforge.client.settings.IKeyConflictContext c) e.setKeyConflictContext(c);
            if (mod instanceof net.neoforged.neoforge.client.settings.KeyModifier m) e.keystone$setModifier(m);
        }
        return k;
    }


    /** NeoForge's FluidModel.Unbaked constructor: FluidTintSource is a BlockTintSource. */
    public static net.minecraft.client.renderer.block.FluidModel.Unbaked fluidModelUnbaked(
            net.minecraft.client.resources.model.sprite.Material still,
            net.minecraft.client.resources.model.sprite.Material flowing,
            net.minecraft.client.resources.model.sprite.Material overlay,
            net.neoforged.neoforge.client.fluid.FluidTintSource tint) {
        return new net.minecraft.client.renderer.block.FluidModel.Unbaked(still, flowing, overlay, tint);
    }
}
