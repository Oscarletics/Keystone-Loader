package dev.keystone.compat.mixin.neo;

import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Vanilla's fire odds per block, for NeoForge's getFlammability / getFireSpreadSpeed defaults. */
@Mixin(FireBlock.class)
public interface FireBlockAccessor {
    @Invoker("getBurnOdds") int keystone$burnOdds(BlockState state);
    @Invoker("getIgniteOdds") int keystone$igniteOdds(BlockState state);
}
