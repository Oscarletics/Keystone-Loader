package net.neoforged.neoforge.capabilities;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;

/** A block capability (26.x shape: capabilities can be marked proxyable); providers come from RegisterCapabilitiesEvent. */
public final class BlockCapability<T, C> extends BaseCapability<T, C> {
    private static final Map<Identifier, BlockCapability<?, ?>> ALL = new LinkedHashMap<>();
    final Map<Block, List<IBlockCapabilityProvider<T, C>>> providers = new IdentityHashMap<>();
    private volatile boolean proxyable;
    private BlockCapability(Identifier n, Class<T> t, Class<C> c) { super(n, t, c); }
    @SuppressWarnings("unchecked")
    public static synchronized <T, C> BlockCapability<T, C> create(Identifier n, Class<T> t, Class<C> c) { return (BlockCapability<T, C>) ALL.computeIfAbsent(n, k -> new BlockCapability<>(n, t, c)); }
    public static <T> BlockCapability<T, Direction> createSided(Identifier n, Class<T> t) { return create(n, t, Direction.class); }
    public static <T> BlockCapability<T, Void> createVoid(Identifier n, Class<T> t) { return create(n, t, Void.class); }
    public static synchronized List<BlockCapability<?, ?>> getAll() { return new ArrayList<>(ALL.values()); }
    public static synchronized List<BlockCapability<?, ?>> getAllProxyable() { List<BlockCapability<?, ?>> r = new ArrayList<>(); for (BlockCapability<?, ?> c : ALL.values()) if (c.proxyable) r.add(c); return r; }
    public boolean isProxyable() { return proxyable; }
    void setProxyable(boolean p) { proxyable = p; }
    public T getCapability(Level l, BlockPos p, BlockState s, BlockEntity be, C ctx) {
        if (s == null) s = l.getBlockState(p);
        if (be == null && s.hasBlockEntity()) be = l.getBlockEntity(p);
        List<IBlockCapabilityProvider<T, C>> ps = providers.get(s.getBlock());
        if (ps != null) for (IBlockCapabilityProvider<T, C> pr : ps) { T r = pr.getCapability(l, p, s, be, ctx); if (r != null) return r; }
        @SuppressWarnings("unchecked") T vanilla = (T) dev.keystone.compat.neoforge.VanillaCapabilities.block(this, l, p, s, be, ctx);
        return vanilla;
    }
}
