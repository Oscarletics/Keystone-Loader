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
    public static net.minecraft.client.KeyMapping keyMapping(String name, Object ctx, com.mojang.blaze3d.platform.InputConstants.Type type, int key, String category) { return ext(new net.minecraft.client.KeyMapping(name, type, key, category), ctx, null); }
    public static net.minecraft.client.KeyMapping keyMapping(String name, Object ctx, com.mojang.blaze3d.platform.InputConstants.Key key, String category) { return ext(new net.minecraft.client.KeyMapping(name, key.getType(), key.getValue(), category), ctx, null); }
    public static net.minecraft.client.KeyMapping keyMapping(String name, Object ctx, Object mod, com.mojang.blaze3d.platform.InputConstants.Type type, int key, String category) { return ext(new net.minecraft.client.KeyMapping(name, type, key, category), ctx, mod); }
    public static net.minecraft.client.KeyMapping keyMapping(String name, Object ctx, Object mod, com.mojang.blaze3d.platform.InputConstants.Key key, String category) { return ext(new net.minecraft.client.KeyMapping(name, key.getType(), key.getValue(), category), ctx, mod); }
    private static net.minecraft.client.KeyMapping ext(net.minecraft.client.KeyMapping k, Object ctx, Object mod) {
        KeyMappingExt e = (KeyMappingExt) (Object) k;
        if (ctx instanceof net.neoforged.neoforge.client.settings.IKeyConflictContext c) e.setKeyConflictContext(c);
        if (mod instanceof net.neoforged.neoforge.client.settings.KeyModifier m) e.keystone$setModifier(m);
        return k;
    }
    // NeoForge's send(CustomPacketPayload) on the client connection
    public static void send(net.minecraft.client.multiplayer.ClientPacketListener l, net.minecraft.network.protocol.common.custom.CustomPacketPayload p) { l.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(p)); }
    public static void send(net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl l, net.minecraft.network.protocol.common.custom.CustomPacketPayload p) { l.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(p)); }
    public static boolean hasChannel(net.minecraft.client.multiplayer.ClientPacketListener l, Object payloadOrId) { return true; }
    public static boolean hasChannel(net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl l, Object payloadOrId) { return true; }
    /** NeoForge's {@code ItemBlockRenderTypes.setRenderLayer}. */
    public static void setRenderLayer(net.minecraft.world.level.block.Block b, net.minecraft.client.renderer.RenderType t) { net.minecraft.client.renderer.ItemBlockRenderTypes.TYPE_BY_BLOCK.put(b, t); }
    public static void setRenderLayer(net.minecraft.world.level.material.Fluid f, net.minecraft.client.renderer.RenderType t) { net.minecraft.client.renderer.ItemBlockRenderTypes.TYPE_BY_FLUID.put(f, t); }
    /** NeoForge BakedModel.applyTransform: apply the display transform, return the same model. */
    public static net.minecraft.client.resources.model.BakedModel applyTransform(net.minecraft.client.resources.model.BakedModel m, net.minecraft.world.item.ItemDisplayContext ctx, com.mojang.blaze3d.vertex.PoseStack pose, boolean leftHand) {
        if (m instanceof net.neoforged.neoforge.client.model.BakedModelWrapper<?> w) return w.applyTransform(ctx, pose, leftHand);
        java.lang.reflect.Method o = own(m.getClass(), "applyTransform", net.minecraft.world.item.ItemDisplayContext.class, com.mojang.blaze3d.vertex.PoseStack.class, boolean.class);
        if (o != null) return (net.minecraft.client.resources.model.BakedModel) invoke(o, m, ctx, pose, leftHand);
        m.getTransforms().getTransform(ctx).apply(leftHand, pose);
        return m;
    }
    private static final java.util.Map<String, java.util.Optional<java.lang.reflect.Method>> OWN = new java.util.concurrent.ConcurrentHashMap<>();
    /** A model's own declaration of a NeoForge IBakedModelExtension method (subclass of a vanilla model, or a NeoForge model class). */
    private static java.lang.reflect.Method own(Class<?> c, String name, Class<?>... params) {
        return OWN.computeIfAbsent(c.getName() + "#" + name + params.length, k -> {
            for (Class<?> x = c; x != null && x != Object.class; x = x.getSuperclass()) {
                if (x == net.neoforged.neoforge.client.model.BakedModelWrapper.class) break;
                try { java.lang.reflect.Method m = x.getDeclaredMethod(name, params); m.setAccessible(true); return java.util.Optional.of(m); } catch (NoSuchMethodException ignored) {}
            }
            return java.util.Optional.empty();
        }).orElse(null);
    }
    private static Object invoke(java.lang.reflect.Method m, Object recv, Object... a) {
        try { return m.invoke(recv, a); } catch (java.lang.reflect.InvocationTargetException e) { if (e.getCause() instanceof RuntimeException r) throw r; throw new RuntimeException(e.getCause()); } catch (IllegalAccessException e) { throw new RuntimeException(e); }
    }
    /** NeoForge BakedModel.getQuads(state, side, rand, data, renderType): the model's own, else the vanilla 3-arg form. */
    @SuppressWarnings("unchecked")
    public static java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> getQuads(net.minecraft.client.resources.model.BakedModel m, net.minecraft.world.level.block.state.BlockState s, net.minecraft.core.Direction d, net.minecraft.util.RandomSource r, net.neoforged.neoforge.client.model.data.ModelData data, net.minecraft.client.renderer.RenderType type) {
        if (m instanceof net.neoforged.neoforge.client.model.BakedModelWrapper<?> w) return w.getQuads(s, d, r, data, type);
        if (m instanceof net.neoforged.neoforge.client.model.IDynamicBakedModel dm) return dm.getQuads(s, d, r, data, type);
        java.lang.reflect.Method o = own(m.getClass(), "getQuads", net.minecraft.world.level.block.state.BlockState.class, net.minecraft.core.Direction.class, net.minecraft.util.RandomSource.class, net.neoforged.neoforge.client.model.data.ModelData.class, net.minecraft.client.renderer.RenderType.class);
        if (o != null) return (java.util.List<net.minecraft.client.renderer.block.model.BakedQuad>) invoke(o, m, s, d, r, data, type);
        return m.getQuads(s, d, r);
    }
    /** NeoForge BakedModel.getRenderPasses: the model's own, else just the model. */
    @SuppressWarnings("unchecked")
    public static java.util.List<net.minecraft.client.resources.model.BakedModel> getRenderPasses(net.minecraft.client.resources.model.BakedModel m, net.minecraft.world.item.ItemStack stack, boolean fabulous) {
        if (m instanceof net.neoforged.neoforge.client.model.BakedModelWrapper<?> w) return w.getRenderPasses(stack, fabulous);
        java.lang.reflect.Method o = own(m.getClass(), "getRenderPasses", net.minecraft.world.item.ItemStack.class, boolean.class);
        if (o != null) return (java.util.List<net.minecraft.client.resources.model.BakedModel>) invoke(o, m, stack, fabulous);
        return java.util.List.of(m);
    }
    /** NeoForge BakedModel.getParticleIcon(ModelData): the model's own, else the vanilla particle icon. */
    public static net.minecraft.client.renderer.texture.TextureAtlasSprite getParticleIcon(net.minecraft.client.resources.model.BakedModel m, net.neoforged.neoforge.client.model.data.ModelData data) {
        if (m instanceof net.neoforged.neoforge.client.model.BakedModelWrapper<?> w) return w.getParticleIcon(data);
        java.lang.reflect.Method o = own(m.getClass(), "getParticleIcon", net.neoforged.neoforge.client.model.data.ModelData.class);
        if (o != null) return (net.minecraft.client.renderer.texture.TextureAtlasSprite) invoke(o, m, data);
        return m.getParticleIcon();
    }
    /** NeoForge GuiGraphics.renderComponentTooltipFromElements: gather (see ClientHooks) and draw at the mouse. */
    public static void renderComponentTooltipFromElements(net.minecraft.client.gui.GuiGraphics g, net.minecraft.client.gui.Font font, java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText, net.minecraft.world.inventory.tooltip.TooltipComponent>> elements, int x, int y, net.minecraft.world.item.ItemStack stack) {
        var comps = net.neoforged.neoforge.client.ClientHooks.gatherTooltipComponentsFromElements(stack, elements, x, g.guiWidth(), g.guiHeight(), font);
        g.renderTooltipInternal(font, comps, x, y, net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner.INSTANCE);
    }
}
