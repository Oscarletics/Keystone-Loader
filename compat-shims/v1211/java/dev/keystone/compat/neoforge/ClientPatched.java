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
}
