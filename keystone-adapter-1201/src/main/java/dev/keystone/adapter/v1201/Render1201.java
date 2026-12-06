package dev.keystone.adapter.v1201;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.keystone.api.Identifier;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.client.render.*;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client rendering hooks on 1.20.1: renderers draw immediately into the frame's buffers; item properties, item and
 * block colours and chunk render layers use the game's own registries.
 */
public final class Render1201 {
    private Render1201() {}

    private static final Set<Object> APPLIED = ConcurrentHashMap.newKeySet();

    /** Immediate-mode {@link RenderContext} over a pose stack and buffer source. */
    static final class Ctx implements RenderContext {
        final PoseStack ps; final MultiBufferSource buf; final int light; final float partial; final long time;
        Ctx(PoseStack ps, MultiBufferSource buf, int light, float partial) {
            this.ps = ps; this.buf = buf; this.light = light; this.partial = partial;
            ClientLevel l = Minecraft.getInstance().level;
            this.time = l == null ? 0 : l.getGameTime();
        }
        private RenderContext op(Runnable r) {
            try { r.run(); RenderHooks1201.OPS_REPLAYED.incrementAndGet(); }
            catch (RuntimeException e) { KeystoneLoader.log("WARN Keystone render call failed: " + e); }
            return this;
        }
        public RenderContext push() { return op(ps::pushPose); }
        public RenderContext pop() { return op(ps::popPose); }
        public RenderContext translate(double x, double y, double z) { return op(() -> ps.translate(x, y, z)); }
        public RenderContext scale(float x, float y, float z) { return op(() -> ps.scale(x, y, z)); }
        public RenderContext rotateX(float d) { return op(() -> ps.mulPose(new org.joml.Quaternionf().rotationX((float) Math.toRadians(d)))); }
        public RenderContext rotateY(float d) { return op(() -> ps.mulPose(new org.joml.Quaternionf().rotationY((float) Math.toRadians(d)))); }
        public RenderContext rotateZ(float d) { return op(() -> ps.mulPose(new org.joml.Quaternionf().rotationZ((float) Math.toRadians(d)))); }
        public RenderContext item(dev.keystone.api.item.ItemStack stack) {
            net.minecraft.world.item.ItemStack mc = stack instanceof Wrappers.StackW w ? w.mc() : net.minecraft.world.item.ItemStack.EMPTY;
            if (mc.isEmpty()) return this;
            Minecraft m = Minecraft.getInstance();
            return op(() -> {
                ps.pushPose();
                ps.scale(0.5f, 0.5f, 0.5f);
                m.getItemRenderer().renderStatic(mc, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ps, buf, m.level, 0);
                ps.popPose();
            });
        }
        public RenderContext item(Identifier item) {
            var it = BuiltInRegistries.ITEM.getOptional(Wrappers.mc(item));
            return it.isPresent() ? item(new Wrappers.StackW(new net.minecraft.world.item.ItemStack(it.get()))) : this;
        }
        public RenderContext block(Identifier block) {
            var b = BuiltInRegistries.BLOCK.getOptional(Wrappers.mc(block));
            if (b.isEmpty()) return this;
            return op(() -> Minecraft.getInstance().getBlockRenderer().renderSingleBlock(b.get().defaultBlockState(), ps, buf, light, OverlayTexture.NO_OVERLAY));
        }
        public RenderContext text(String text, int argb) {
            Minecraft m = Minecraft.getInstance();
            return op(() -> {
                ps.pushPose();
                ps.mulPose(m.getEntityRenderDispatcher().cameraOrientation());
                ps.scale(1f / 64f, -1f / 64f, 1f / 64f);
                float x = -m.font.width(text) / 2f;
                m.font.drawInBatch(text, x, 0f, argb, false, ps.last().pose(), buf, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, light);
                ps.popPose();
            });
        }
        public float partialTick() { return partial; }
        public long gameTime() { return time; }
    }

    // ---- block entities ---------------------------------------------------------------------------------------

    /** Called from the BlockEntityRenderers mixin: adds or wraps renderers for registered blocks. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addBlockEntityRenderers(Map map) {
        for (Identifier block : RenderHooks1201.BLOCK_ENTITY.keySet()) {
            var b = BuiltInRegistries.BLOCK.getOptional(Wrappers.mc(block));
            if (b.isEmpty()) { KeystoneLoader.log("WARN block entity renderer for unknown block " + block); continue; }
            boolean found = false;
            for (var type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
                if (!type.isValid(b.get().defaultBlockState())) continue;
                found = true;
                Object existing = map.get(type);
                if (existing instanceof KeystoneBER) continue;
                map.put(type, new KeystoneBER((net.minecraft.client.renderer.blockentity.BlockEntityRenderer) existing));
            }
            if (!found) KeystoneLoader.log("WARN block " + block + " has no block entity; its renderer is unused");
        }
    }

    /** Wraps an optional vanilla renderer and adds the Keystone renderer's drawing. */
    static final class KeystoneBER<T extends net.minecraft.world.level.block.entity.BlockEntity> implements net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T> {
        final net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T> delegate;
        KeystoneBER(net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T> delegate) { this.delegate = delegate; }
        @Override public void render(T be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            if (delegate != null) delegate.render(be, pt, ps, buf, light, overlay);
            BlockEntityRenderer r = RenderHooks1201.BLOCK_ENTITY.get(Wrappers.id(BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock())));
            if (r == null) return;
            ps.pushPose();
            try {
                r.render(be instanceof dev.keystone.api.block.BlockEntity kbe ? kbe : new VanillaBE(be), new Ctx(ps, buf, light, pt));
                RenderHooks1201.BER_FRAMES.incrementAndGet();
            } catch (RuntimeException e) { KeystoneLoader.log("WARN block entity renderer failed: " + e); }
            ps.popPose();
        }
        @Override public boolean shouldRenderOffScreen(T be) { return delegate != null && delegate.shouldRenderOffScreen(be); }
        @Override public int getViewDistance() { return delegate != null ? delegate.getViewDistance() : 64; }
        @Override public boolean shouldRender(T be, net.minecraft.world.phys.Vec3 cam) {
            return delegate != null ? delegate.shouldRender(be, cam) : net.minecraft.client.renderer.blockentity.BlockEntityRenderer.super.shouldRender(be, cam);
        }
    }

    /** A vanilla block entity seen through the Keystone API (its data is not saved). */
    record VanillaBE(net.minecraft.world.level.block.entity.BlockEntity mc) implements dev.keystone.api.block.BlockEntity {
        private static final Map<net.minecraft.world.level.block.entity.BlockEntity, dev.keystone.api.block.PersistentData> DATA = Collections.synchronizedMap(new WeakHashMap<>());
        public Identifier typeId() { return Wrappers.id(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(mc.getType())); }
        public dev.keystone.api.world.BlockPos pos() { var p = mc.getBlockPos(); return new dev.keystone.api.world.BlockPos(p.getX(), p.getY(), p.getZ()); }
        public dev.keystone.api.world.World world() { return mc.getLevel() instanceof net.minecraft.server.level.ServerLevel sl ? new Wrappers.WorldW(sl) : null; }
        public dev.keystone.api.block.PersistentData data() { return DATA.computeIfAbsent(mc, k -> new dev.keystone.api.block.PersistentData()); }
        public void setChanged() { mc.setChanged(); }
    }

    // ---- entities ---------------------------------------------------------------------------------------------

    /** Called after {@code EntityRenderDispatcher.render}; x, y, z are the entity's camera-relative position. */
    public static void renderEntity(net.minecraft.world.entity.Entity e, double x, double y, double z, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        if (RenderHooks1201.ENTITY.isEmpty()) return;
        List<EntityRenderHook> hooks = RenderHooks1201.ENTITY.get(Wrappers.id(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType())));
        if (hooks == null) return;
        dev.keystone.api.entity.Entity w = Entities1201.wrap(e);
        ps.pushPose();
        ps.translate(x, y, z);
        for (EntityRenderHook h : hooks) {
            ps.pushPose();
            try { h.render(w, new Ctx(ps, buf, light, pt)); RenderHooks1201.ENTITY_FRAMES.incrementAndGet(); }
            catch (RuntimeException ex) { KeystoneLoader.log("WARN entity render hook failed: " + ex); }
            ps.popPose();
        }
        ps.popPose();
    }

    // ---- items, colours, layers -------------------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    static Map<Object, Object> staticMap(Class<?> owner, String keyType) throws IllegalAccessException {
        for (Field f : owner.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) || f.getType() != Map.class) continue;
            if (f.getGenericType() instanceof ParameterizedType p && p.getActualTypeArguments()[0].getTypeName().equals(keyType)
                    && !p.getActualTypeArguments()[1].getTypeName().startsWith("java.util.Map")) {
                f.setAccessible(true);
                return (Map<Object, Object>) f.get(null);
            }
        }
        throw new IllegalStateException("no static Map<" + keyType + ", ...> in " + owner.getName());
    }

    static float property(ItemProperty p, net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.LivingEntity holder) {
        RenderHooks1201.PROPERTY_CALLS.incrementAndGet();
        try { return p.value(new Wrappers.StackW(stack), holder == null ? null : Entities1201.wrap(holder)); }
        catch (RuntimeException e) { return 0f; }
    }

    static RenderType layer(RenderLayer l) {
        switch (l) {
            case CUTOUT: return RenderType.cutout();
            case CUTOUT_MIPPED: return RenderType.cutoutMipped();
            case TRANSLUCENT: return RenderType.translucent();
            default: return RenderType.solid();
        }
    }

    private static net.minecraft.client.color.item.ItemColors itemColors;

    /** The client's item colours (a private field, found by type). */
    static net.minecraft.client.color.item.ItemColors itemColors(Minecraft mc) {
        if (itemColors != null) return itemColors;
        for (Field f : Minecraft.class.getDeclaredFields()) {
            if (f.getType() != net.minecraft.client.color.item.ItemColors.class || Modifier.isStatic(f.getModifiers())) continue;
            try { f.setAccessible(true); itemColors = (net.minecraft.client.color.item.ItemColors) f.get(mc); }
            catch (ReflectiveOperationException | RuntimeException e) { KeystoneLoader.log("WARN item colours unavailable: " + e); }
        }
        return itemColors;
    }

    /** Applies everything registered so far; called after client init and again whenever a hook is added later. */
    public static void apply() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || itemColors(mc) == null || mc.getBlockColors() == null) return;
        try {
            Map<Object, Object> generic = staticMap(net.minecraft.client.renderer.item.ItemProperties.class, "net.minecraft.resources.ResourceLocation");
            for (Map.Entry<Identifier, ItemProperty> e : RenderHooks1201.ITEM_PROPERTIES.entrySet()) {
                if (!APPLIED.add("p:" + e.getKey())) continue;
                ItemProperty p = e.getValue();
                generic.put(Wrappers.mc(e.getKey()), (net.minecraft.client.renderer.item.ClampedItemPropertyFunction) (stack, level, holder, seed) -> property(p, stack, holder));
            }
        } catch (ReflectiveOperationException | RuntimeException ex) { KeystoneLoader.log("WARN item properties unavailable: " + ex); }
        for (Map.Entry<Identifier, ItemTint> e : RenderHooks1201.ITEM_TINTS.entrySet()) {
            if (!APPLIED.add("i:" + e.getKey())) continue;
            var it = BuiltInRegistries.ITEM.getOptional(Wrappers.mc(e.getKey()));
            if (it.isEmpty()) { KeystoneLoader.log("WARN item tint for unknown item " + e.getKey()); continue; }
            ItemTint t = e.getValue();
            itemColors(mc).register((stack, layer) -> {
                RenderHooks1201.TINT_CALLS.incrementAndGet();
                try { return 0xFF000000 | t.color(new Wrappers.StackW(stack), layer); } catch (RuntimeException ex) { return -1; }
            }, it.get());
        }
        for (Map.Entry<Identifier, BlockTint> e : RenderHooks1201.BLOCK_TINTS.entrySet()) {
            if (!APPLIED.add("b:" + e.getKey())) continue;
            var b = BuiltInRegistries.BLOCK.getOptional(Wrappers.mc(e.getKey()));
            if (b.isEmpty()) { KeystoneLoader.log("WARN block tint for unknown block " + e.getKey()); continue; }
            BlockTint t = e.getValue();
            mc.getBlockColors().register((state, getter, pos, idx) -> {
                RenderHooks1201.BLOCK_TINT_CALLS.incrementAndGet();
                try { return 0xFF000000 | t.color(new Wrappers.StateW(state), pos == null ? null : new dev.keystone.api.world.BlockPos(pos.getX(), pos.getY(), pos.getZ())); }
                catch (RuntimeException ex) { return -1; }
            }, b.get());
            // The block's item uses the same colour (with no position) unless it has its own item tint.
            var item = b.get().asItem();
            if (item != net.minecraft.world.item.Items.AIR && !RenderHooks1201.ITEM_TINTS.containsKey(e.getKey())) {
                var state = b.get().defaultBlockState();
                itemColors(mc).register((stack, layer) -> {
                    RenderHooks1201.BLOCK_TINT_CALLS.incrementAndGet();
                    try { return 0xFF000000 | t.color(new Wrappers.StateW(state), null); } catch (RuntimeException ex) { return -1; }
                }, item);
            }
        }
        try {
            Map<Object, Object> layers = staticMap(net.minecraft.client.renderer.ItemBlockRenderTypes.class, "net.minecraft.world.level.block.Block");
            // Glass and plant blocks default to cutout so transparent pixels are not drawn black.
            for (Map.Entry<Identifier, BlockDefinition> e : Runtime1201.BLOCKS.pending.entrySet()) {
                BlockDefinition.Material m = e.getValue().material();
                if (m != BlockDefinition.Material.GLASS && m != BlockDefinition.Material.PLANT) continue;
                if (RenderHooks1201.LAYERS.containsKey(e.getKey()) || !APPLIED.add("d:" + e.getKey())) continue;
                BuiltInRegistries.BLOCK.getOptional(Wrappers.mc(e.getKey())).ifPresent(b -> layers.put(b, RenderType.cutout()));
            }
            for (Map.Entry<Identifier, RenderLayer> e : RenderHooks1201.LAYERS.entrySet()) {
                if (!APPLIED.add("l:" + e.getKey() + "=" + e.getValue())) continue;
                var b = BuiltInRegistries.BLOCK.getOptional(Wrappers.mc(e.getKey()));
                if (b.isEmpty()) { KeystoneLoader.log("WARN render layer for unknown block " + e.getKey()); continue; }
                layers.put(b.get(), layer(e.getValue()));
            }
        } catch (ReflectiveOperationException | RuntimeException ex) { KeystoneLoader.log("WARN block render layers unavailable: " + ex); }
    }

    /** The layer the game will use for a block, for the smoke test. */
    static String layerOf(Identifier block) {
        var b = BuiltInRegistries.BLOCK.getOptional(Wrappers.mc(block));
        return b.isEmpty() ? "missing" : String.valueOf(net.minecraft.client.renderer.ItemBlockRenderTypes.getChunkRenderType(b.get().defaultBlockState()));
    }
}
