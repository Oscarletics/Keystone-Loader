package net.neoforged.neoforge.capabilities;

@FunctionalInterface public interface IBlockCapabilityProvider<T, C> {
    T getCapability(net.minecraft.world.level.Level l, net.minecraft.core.BlockPos p, net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.block.entity.BlockEntity be, C ctx);
}
