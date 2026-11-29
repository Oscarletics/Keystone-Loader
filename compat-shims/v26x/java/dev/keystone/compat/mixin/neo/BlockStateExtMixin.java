package dev.keystone.compat.mixin.neo;

import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.extensions.IBlockStateExtension;
import org.spongepowered.asm.mixin.Mixin;

/** BlockState gets NeoForge's IBlockStateExtension methods (each asks the block's IBlockExtension). */
@Mixin(BlockState.class)
abstract class BlockStateExtMixin implements IBlockStateExtension {}
