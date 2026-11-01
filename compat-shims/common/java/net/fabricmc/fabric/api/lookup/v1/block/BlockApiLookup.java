package net.fabricmc.fabric.api.lookup.v1.block;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Finds an API instance (e.g. an item storage) for a block in the world; providers register per block, block entity type or as fallback. */
public interface BlockApiLookup<A, C> {
    /** @return the lookup registered under {@code id}, created on first use */
    @SuppressWarnings("unchecked")
    static <A, C> BlockApiLookup<A, C> get(ResourceLocation id, Class<A> apiClass, Class<C> contextClass) {
        return (BlockApiLookup<A, C>) Impl.LOOKUPS.computeIfAbsent(id, k -> new Impl<A, C>(id, apiClass, contextClass));
    }

    A find(Level world, BlockPos pos, BlockState state, BlockEntity blockEntity, C context);
    default A find(Level world, BlockPos pos, C context) { return find(world, pos, null, null, context); }
    void registerForBlocks(BlockApiProvider<A, C> provider, Block... blocks);
    void registerForBlockEntities(BlockEntityApiProvider<A, C> provider, BlockEntityType<?>... types);
    @SuppressWarnings("unchecked")
    default <T extends BlockEntity> void registerForBlockEntity(java.util.function.BiFunction<? super T, C, A> provider, BlockEntityType<T> type) {
        registerForBlockEntities((be, ctx) -> provider.apply((T) be, ctx), type);
    }
    default void registerSelf(BlockEntityType<?>... types) {
        registerForBlockEntities((be, ctx) -> apiClass().isInstance(be) ? apiClass().cast(be) : null, types);
    }
    void registerFallback(BlockApiProvider<A, C> provider);
    ResourceLocation getId();
    Class<A> apiClass();
    Class<C> contextClass();

    @FunctionalInterface interface BlockApiProvider<A, C> { A find(Level world, BlockPos pos, BlockState state, BlockEntity blockEntity, C context); }
    @FunctionalInterface interface BlockEntityApiProvider<A, C> { A find(BlockEntity blockEntity, C context); }

    /** Keystone implementation. */
    final class Impl<A, C> implements BlockApiLookup<A, C> {
        static final Map<ResourceLocation, BlockApiLookup<?, ?>> LOOKUPS = new ConcurrentHashMap<>();
        private final ResourceLocation id; private final Class<A> api; private final Class<C> ctx;
        private final Map<Block, BlockApiProvider<A, C>> blocks = new IdentityHashMap<>();
        private final Map<BlockEntityType<?>, BlockEntityApiProvider<A, C>> types = new IdentityHashMap<>();
        private final List<BlockApiProvider<A, C>> fallbacks = new ArrayList<>();
        Impl(ResourceLocation id, Class<A> api, Class<C> ctx) { this.id = id; this.api = api; this.ctx = ctx; }

        @Override public synchronized A find(Level world, BlockPos pos, BlockState state, BlockEntity be, C context) {
            if (state == null) state = world.getBlockState(pos);
            if (be == null && state.hasBlockEntity()) be = world.getBlockEntity(pos);
            BlockApiProvider<A, C> bp = blocks.get(state.getBlock());
            if (bp != null) { A a = bp.find(world, pos, state, be, context); if (a != null) return a; }
            if (be != null) {
                BlockEntityApiProvider<A, C> tp = types.get(be.getType());
                if (tp != null) { A a = tp.find(be, context); if (a != null) return a; }
            }
            for (BlockApiProvider<A, C> f : fallbacks) { A a = f.find(world, pos, state, be, context); if (a != null) return a; }
            return null;
        }
        @Override public synchronized void registerForBlocks(BlockApiProvider<A, C> p, Block... bs) { for (Block b : bs) blocks.put(b, p); }
        @Override public synchronized void registerForBlockEntities(BlockEntityApiProvider<A, C> p, BlockEntityType<?>... ts) { for (BlockEntityType<?> t : ts) types.put(t, p); }
        @Override public synchronized void registerFallback(BlockApiProvider<A, C> p) { fallbacks.add(p); }
        @Override public ResourceLocation getId() { return id; }
        @Override public Class<A> apiClass() { return api; }
        @Override public Class<C> contextClass() { return ctx; }
    }
}
