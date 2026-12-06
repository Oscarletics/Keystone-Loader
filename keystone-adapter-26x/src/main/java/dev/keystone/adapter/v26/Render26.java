package dev.keystone.adapter.v26;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.keystone.api.Identifier;
import dev.keystone.api.client.render.*;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Client rendering hooks on 26.x. Renderers record their calls during the extract (render state) pass and the
 * recorded operations are replayed in the submit pass, matching 26.x's two-phase renderer design.
 */
public final class Render26 {
    private Render26() {}

    static final Map<Identifier, BlockEntityRenderer> BLOCK_ENTITY = RenderHooks26.BLOCK_ENTITY;
    static final Map<Identifier, List<EntityRenderHook>> ENTITY = RenderHooks26.ENTITY;
    static final Map<Identifier, ItemProperty> ITEM_PROPERTIES = RenderHooks26.ITEM_PROPERTIES;
    static final Map<Identifier, ItemTint> ITEM_TINTS = RenderHooks26.ITEM_TINTS;
    static final Map<Identifier, BlockTint> BLOCK_TINTS = RenderHooks26.BLOCK_TINTS;
    static final AtomicInteger BER_FRAMES = RenderHooks26.BER_FRAMES, ENTITY_FRAMES = RenderHooks26.ENTITY_FRAMES, PROPERTY_CALLS = RenderHooks26.PROPERTY_CALLS,
            TINT_CALLS = RenderHooks26.TINT_CALLS, BLOCK_TINT_CALLS = RenderHooks26.BLOCK_TINT_CALLS, OPS_REPLAYED = RenderHooks26.OPS_REPLAYED;
    private static final Set<Identifier> TINTS_APPLIED = ConcurrentHashMap.newKeySet();
    private static final Map<Object, List<Op>> OPS = Collections.synchronizedMap(new WeakHashMap<>());
    private static BlockModelResolver blockResolver;

    // ---- operations -------------------------------------------------------------------------------------------

    interface Op { void run(PoseStack ps, SubmitNodeCollector c, int light, CameraRenderState cam); }

    /** Records {@link RenderContext} calls with prebuilt render states. */
    static final class Recorder implements RenderContext {
        final List<Op> ops = new ArrayList<>();
        final float partial; final long time;
        Recorder(float partial, long time) { this.partial = partial; this.time = time; }
        public RenderContext push() { ops.add((ps, c, l, cam) -> ps.pushPose()); return this; }
        public RenderContext pop() { ops.add((ps, c, l, cam) -> ps.popPose()); return this; }
        public RenderContext translate(double x, double y, double z) { ops.add((ps, c, l, cam) -> ps.translate(x, y, z)); return this; }
        public RenderContext scale(float x, float y, float z) { ops.add((ps, c, l, cam) -> ps.scale(x, y, z)); return this; }
        public RenderContext rotateX(float d) { ops.add((ps, c, l, cam) -> ps.rotateAround(new org.joml.Quaternionf().rotationX((float) Math.toRadians(d)), 0f, 0f, 0f)); return this; }
        public RenderContext rotateY(float d) { ops.add((ps, c, l, cam) -> ps.rotateAround(new org.joml.Quaternionf().rotationY((float) Math.toRadians(d)), 0f, 0f, 0f)); return this; }
        public RenderContext rotateZ(float d) { ops.add((ps, c, l, cam) -> ps.rotateAround(new org.joml.Quaternionf().rotationZ((float) Math.toRadians(d)), 0f, 0f, 0f)); return this; }
        public RenderContext item(dev.keystone.api.item.ItemStack stack) {
            net.minecraft.world.item.ItemStack mc = stack instanceof Wrappers.StackW w ? w.mc() : net.minecraft.world.item.ItemStack.EMPTY;
            if (mc.isEmpty()) return this;
            Minecraft m = Minecraft.getInstance();
            ItemStackRenderState st = new ItemStackRenderState();
            m.getItemModelResolver().updateForTopItem(st, mc, ItemDisplayContext.FIXED, m.level, null, 0);
            ops.add((ps, c, l, cam) -> {
                ps.pushPose();
                ps.scale(0.5f, 0.5f, 0.5f);
                st.submit(ps, c, l, OverlayTexture.NO_OVERLAY, 0);
                ps.popPose();
            });
            return this;
        }
        public RenderContext item(Identifier item) {
            var it = BuiltInRegistries.ITEM.getOptional(Wrappers.mc(item));
            return it.isPresent() ? item(new Wrappers.StackW(new net.minecraft.world.item.ItemStack(it.get()))) : this;
        }
        public RenderContext block(Identifier block) {
            var b = BuiltInRegistries.BLOCK.getOptional(Wrappers.mc(block));
            if (b.isEmpty()) return this;
            BlockModelRenderState st = new BlockModelRenderState();
            resolver().update(st, b.get().defaultBlockState(), BlockDisplayContext.create());
            ops.add((ps, c, l, cam) -> st.submit(ps, c, l, OverlayTexture.NO_OVERLAY, 0));
            return this;
        }
        public RenderContext text(String text, int argb) {
            Minecraft m = Minecraft.getInstance();
            FormattedCharSequence seq = Component.literal(text).getVisualOrderText();
            float x = -m.font.width(seq) / 2f;
            ops.add((ps, c, l, cam) -> {
                ps.pushPose();
                if (cam != null && cam.orientation != null) ps.rotateAround(cam.orientation, 0f, 0f, 0f);
                ps.scale(1f / 64f, -1f / 64f, 1f / 64f);
                c.submitText(ps, x, 0f, seq, false, net.minecraft.client.gui.Font.DisplayMode.NORMAL, l, argb, 0, 0);
                ps.popPose();
            });
            return this;
        }
        public float partialTick() { return partial; }
        public long gameTime() { return time; }
    }

    static BlockModelResolver resolver() {
        if (blockResolver == null) blockResolver = new BlockModelResolver(Minecraft.getInstance().getModelManager());
        return blockResolver;
    }

    static long gameTime() {
        ClientLevel l = Minecraft.getInstance().level;
        return l == null ? 0 : l.getGameTime();
    }

    static void replay(Object state, PoseStack ps, SubmitNodeCollector c, int light, CameraRenderState cam) {
        List<Op> ops = OPS.get(state);
        if (ops == null || ops.isEmpty()) return;
        ps.pushPose();
        try {
            for (Op op : ops) { op.run(ps, c, light, cam); OPS_REPLAYED.incrementAndGet(); }
        } catch (RuntimeException e) {
            KeystoneLoader.log("WARN Keystone render replay failed: " + e);
        }
        ps.popPose();
    }

    // ---- block entities ---------------------------------------------------------------------------------------

    /** Called from the BlockEntityRenderers mixin: adds or wraps renderers for registered blocks. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addBlockEntityRenderers(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context ctx,
                                               Map<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.client.renderer.blockentity.BlockEntityRenderer<?, ?>> map) {
        for (Identifier block : BLOCK_ENTITY.keySet()) {
            var b = BuiltInRegistries.BLOCK.getOptional(Wrappers.mc(block));
            if (b.isEmpty()) { KeystoneLoader.log("WARN block entity renderer for unknown block " + block); continue; }
            boolean found = false;
            for (var type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
                if (!type.isValid(b.get().defaultBlockState())) continue;
                found = true;
                var existing = map.get(type);
                if (existing instanceof KeystoneBER) continue;
                map.put(type, new KeystoneBER(existing));
            }
            if (!found) KeystoneLoader.log("WARN block " + block + " has no block entity; its renderer is unused");
        }
    }

    /** Wraps an optional vanilla renderer and adds the Keystone renderer's recorded drawing. */
    static final class KeystoneBER<T extends net.minecraft.world.level.block.entity.BlockEntity, S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState>
            implements net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T, S> {
        final net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T, S> delegate;
        KeystoneBER(net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T, S> delegate) { this.delegate = delegate; }

        @SuppressWarnings("unchecked")
        @Override public S createRenderState() {
            return delegate != null ? delegate.createRenderState() : (S) new net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState();
        }
        @Override public void extractRenderState(T be, S st, float pt, net.minecraft.world.phys.Vec3 cam,
                                                 net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay crumbling) {
            if (delegate != null) delegate.extractRenderState(be, st, pt, cam, crumbling);
            else net.minecraft.client.renderer.blockentity.BlockEntityRenderer.super.extractRenderState(be, st, pt, cam, crumbling);
            BlockEntityRenderer r = BLOCK_ENTITY.get(Wrappers.id(BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock())));
            if (r == null) { OPS.remove(st); return; }
            Recorder rec = new Recorder(pt, gameTime());
            try {
                r.render(be instanceof dev.keystone.api.block.BlockEntity kbe ? kbe : new VanillaBE(be), rec);
                BER_FRAMES.incrementAndGet();
            } catch (RuntimeException e) { KeystoneLoader.log("WARN block entity renderer failed: " + e); }
            OPS.put(st, rec.ops);
        }
        @Override public void submit(S st, PoseStack ps, SubmitNodeCollector c, CameraRenderState cam) {
            if (delegate != null) delegate.submit(st, ps, c, cam);
            replay(st, ps, c, st.lightCoords, cam);
        }
        @Override public boolean shouldRenderOffScreen() { return delegate != null && delegate.shouldRenderOffScreen(); }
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

    /** Called when an entity's render state is created each frame. */
    public static void recordEntity(net.minecraft.world.entity.Entity e, EntityRenderState st, float pt) {
        if (ENTITY.isEmpty() || st == null) return;
        List<EntityRenderHook> hooks = ENTITY.get(Wrappers.id(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType())));
        if (hooks == null) { OPS.remove(st); return; }
        Recorder rec = new Recorder(pt, gameTime());
        dev.keystone.api.entity.Entity w = Entities26.wrap(e);
        for (EntityRenderHook h : hooks) {
            try { h.render(w, rec); ENTITY_FRAMES.incrementAndGet(); }
            catch (RuntimeException ex) { KeystoneLoader.log("WARN entity render hook failed: " + ex); }
        }
        OPS.put(st, rec.ops);
    }

    /** Called at the head of {@code EntityRenderDispatcher.submit}; x, y, z are the entity's camera-relative position. */
    public static void submitEntity(EntityRenderState st, CameraRenderState cam, double x, double y, double z, PoseStack ps, SubmitNodeCollector c) {
        if (ENTITY.isEmpty() || !OPS.containsKey(st)) return;
        ps.pushPose();
        ps.translate(x, y, z);
        replay(st, ps, c, st.lightCoords, cam);
        ps.popPose();
    }

    // ---- items --------------------------------------------------------------------------------------------------

    /** {@code "property": "keystone:property", "id": "mod:name"} in a range_dispatch item model. */
    public record KeystoneProperty(net.minecraft.resources.Identifier id) implements RangeSelectItemModelProperty {
        public static final MapCodec<KeystoneProperty> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                net.minecraft.resources.Identifier.CODEC.fieldOf("id").forGetter(KeystoneProperty::id)).apply(i, KeystoneProperty::new));
        @Override public float get(net.minecraft.world.item.ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
            ItemProperty p = ITEM_PROPERTIES.get(Wrappers.id(id));
            if (p == null) return 0f;
            PROPERTY_CALLS.incrementAndGet();
            net.minecraft.world.entity.Entity holder = owner instanceof net.minecraft.world.entity.Entity en ? en : owner == null ? null : owner.asLivingEntity();
            try { return p.value(new Wrappers.StackW(stack), holder == null ? null : Entities26.wrap(holder)); }
            catch (RuntimeException e) { return 0f; }
        }
        @Override public MapCodec<KeystoneProperty> type() { return CODEC; }
    }

    /** {@code {"type": "keystone:tint", "layer": 0}} in an item model's tints. */
    public record KeystoneTint(int layer, int fallback) implements ItemTintSource {
        public static final MapCodec<KeystoneTint> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                com.mojang.serialization.Codec.INT.optionalFieldOf("layer", 0).forGetter(KeystoneTint::layer),
                com.mojang.serialization.Codec.INT.optionalFieldOf("default", -1).forGetter(KeystoneTint::fallback)).apply(i, KeystoneTint::new));
        @Override public int calculate(net.minecraft.world.item.ItemStack stack, ClientLevel level, net.minecraft.world.entity.LivingEntity owner) {
            ItemTint t = ITEM_TINTS.get(Wrappers.id(BuiltInRegistries.ITEM.getKey(stack.getItem())));
            if (t == null) return fallback;
            TINT_CALLS.incrementAndGet();
            try { return 0xFF000000 | t.color(new Wrappers.StackW(stack), layer); }
            catch (RuntimeException e) { return fallback; }
        }
        @Override public MapCodec<KeystoneTint> type() { return CODEC; }
    }

    // ---- block tints ------------------------------------------------------------------------------------------

    /** Client-only code; kept in its own class so servers never load it. */
    static final class ClientSide {
        static void applyBlockTints() {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.getBlockColors() == null) return;
            for (Map.Entry<Identifier, BlockTint> e : BLOCK_TINTS.entrySet()) {
                if (!TINTS_APPLIED.add(e.getKey())) continue;
                var b = BuiltInRegistries.BLOCK.getOptional(Wrappers.mc(e.getKey()));
                if (b.isEmpty()) { KeystoneLoader.log("WARN block tint for unknown block " + e.getKey()); continue; }
                BlockTint tint = e.getValue();
                BlockTintSource src = new BlockTintSource() {
                    @Override public int color(net.minecraft.world.level.block.state.BlockState s) { return call(s, null); }
                    @Override public int colorInWorld(net.minecraft.world.level.block.state.BlockState s, net.minecraft.client.renderer.block.BlockAndTintGetter g, net.minecraft.core.BlockPos p) { return call(s, p); }
                    int call(net.minecraft.world.level.block.state.BlockState s, net.minecraft.core.BlockPos p) {
                        BLOCK_TINT_CALLS.incrementAndGet();
                        try { return 0xFF000000 | tint.color(new Wrappers.StateW(s), p == null ? null : new dev.keystone.api.world.BlockPos(p.getX(), p.getY(), p.getZ())); }
                        catch (RuntimeException ex) { return -1; }
                    }
                };
                mc.getBlockColors().register(List.of(src), b.get());
            }
        }
    }
}
