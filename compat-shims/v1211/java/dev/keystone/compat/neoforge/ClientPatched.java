package dev.keystone.compat.neoforge;

import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** Client-side members NeoForge patches into vanilla classes (see {@link Patched}). */
public final class ClientPatched {
    private ClientPatched() {}
    /** NeoForge's {@code ItemProperties.register(Item, ResourceLocation, ItemPropertyFunction)} overload. */
    public static void registerItemProperty(Item item, ResourceLocation id, ItemPropertyFunction f) {
        ItemProperties.register(item, id, f instanceof ClampedItemPropertyFunction c ? c : (ClampedItemPropertyFunction) f::call);
    }
    // NeoForge's KeyMapping constructors (context and modifier typed Object: those classes are generated stubs)
    // with a conflict context and modifier; Keystone keeps vanilla conflict rules
    public static net.minecraft.client.KeyMapping keyMapping(String name, Object ctx, com.mojang.blaze3d.platform.InputConstants.Type type, int key, String category) { return new net.minecraft.client.KeyMapping(name, type, key, category); }
    public static net.minecraft.client.KeyMapping keyMapping(String name, Object ctx, com.mojang.blaze3d.platform.InputConstants.Key key, String category) { return new net.minecraft.client.KeyMapping(name, key.getType(), key.getValue(), category); }
    public static net.minecraft.client.KeyMapping keyMapping(String name, Object ctx, Object mod, com.mojang.blaze3d.platform.InputConstants.Type type, int key, String category) { return new net.minecraft.client.KeyMapping(name, type, key, category); }
    public static net.minecraft.client.KeyMapping keyMapping(String name, Object ctx, Object mod, com.mojang.blaze3d.platform.InputConstants.Key key, String category) { return new net.minecraft.client.KeyMapping(name, key.getType(), key.getValue(), category); }
    // NeoForge's send(CustomPacketPayload) on the client connection
    public static void send(net.minecraft.client.multiplayer.ClientPacketListener l, net.minecraft.network.protocol.common.custom.CustomPacketPayload p) { l.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(p)); }
    public static void send(net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl l, net.minecraft.network.protocol.common.custom.CustomPacketPayload p) { l.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(p)); }
    public static boolean hasChannel(net.minecraft.client.multiplayer.ClientPacketListener l, Object payloadOrId) { return true; }
    public static boolean hasChannel(net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl l, Object payloadOrId) { return true; }
    /** NeoForge's {@code ItemBlockRenderTypes.setRenderLayer}. */
    public static void setRenderLayer(net.minecraft.world.level.block.Block b, net.minecraft.client.renderer.RenderType t) { net.minecraft.client.renderer.ItemBlockRenderTypes.TYPE_BY_BLOCK.put(b, t); }
    public static void setRenderLayer(net.minecraft.world.level.material.Fluid f, net.minecraft.client.renderer.RenderType t) { net.minecraft.client.renderer.ItemBlockRenderTypes.TYPE_BY_FLUID.put(f, t); }
}
