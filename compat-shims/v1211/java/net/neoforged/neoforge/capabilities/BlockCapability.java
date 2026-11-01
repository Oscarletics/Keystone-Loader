package net.neoforged.neoforge.capabilities;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
/** A block capability; providers come from RegisterCapabilitiesEvent. */
public final class BlockCapability<T, C> extends BaseCapability<T, C> {
    private static final Map<ResourceLocation, BlockCapability<?, ?>> ALL = new HashMap<>();
    final Map<Block, List<IBlockCapabilityProvider<T, C>>> byBlock = new IdentityHashMap<>();
    private BlockCapability(ResourceLocation n, Class<T> t, Class<C> c) { super(n, t, c); }
    @SuppressWarnings("unchecked")
    public static synchronized <T, C> BlockCapability<T, C> create(ResourceLocation n, Class<T> t, Class<C> c) { return (BlockCapability<T, C>) ALL.computeIfAbsent(n, k -> new BlockCapability<>(n, t, c)); }
    public static <T> BlockCapability<T, Direction> createSided(ResourceLocation n, Class<T> t) { return create(n, t, Direction.class); }
    public static <T> BlockCapability<T, Void> createVoid(ResourceLocation n, Class<T> t) { return create(n, t, Void.class); }
    public static synchronized List<BlockCapability<?, ?>> getAll() { return new ArrayList<>(ALL.values()); }
    public T getCapability(Level l, BlockPos p, BlockState s, BlockEntity be, C ctx) {
        if (s == null) s = l.getBlockState(p);
        if (be == null && s.hasBlockEntity()) be = l.getBlockEntity(p);
        List<IBlockCapabilityProvider<T, C>> ps = byBlock.get(s.getBlock());
        if (ps != null) for (IBlockCapabilityProvider<T, C> pr : ps) { T r = pr.getCapability(l, p, s, be, ctx); if (r != null) return r; }
        return null;
    }
}
