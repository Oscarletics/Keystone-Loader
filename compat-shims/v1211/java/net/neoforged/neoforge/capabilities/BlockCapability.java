package net.neoforged.neoforge.capabilities;

import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
/** Keystone has no capability providers yet, so lookups find nothing. */
public final class BlockCapability<T, C> {
    private final ResourceLocation name; private final Class<T> type; private final Class<C> context;
    private BlockCapability(ResourceLocation n, Class<T> t, Class<C> c) { name = n; type = t; context = c; }
    public static <T, C> BlockCapability<T, C> create(ResourceLocation n, Class<T> t, Class<C> c) { return new BlockCapability<>(n, t, c); }
    public static <T> BlockCapability<T, Direction> createSided(ResourceLocation n, Class<T> t) { return create(n, t, Direction.class); }
    public static <T> BlockCapability<T, Void> createVoid(ResourceLocation n, Class<T> t) { return create(n, t, Void.class); }
    public ResourceLocation name() { return name; }
    public Class<T> typeClass() { return type; }
    public Class<C> contextClass() { return context; }
    public T getCapability(Level l, BlockPos p, BlockState s, BlockEntity be, C ctx) { return null; }
}
