package dev.keystone.compat.mixin.neo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.extensions.IBlockExtension;
import org.spongepowered.asm.mixin.Mixin;

/** Block gets NeoForge's IBlockExtension methods; getCloneItemStack with a player needs vanilla's protected one. */
@Mixin(Block.class)
abstract class BlockExtMixin extends BlockBehaviour implements IBlockExtension {
    private BlockExtMixin(BlockBehaviour.Properties p) { super(p); }
    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        return this.getCloneItemStack(level, pos, state, includeData);
    }
}
