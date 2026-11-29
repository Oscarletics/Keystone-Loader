package net.neoforged.neoforge.common;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * NeoForge's shearable target (blocks and entities). Defaults follow vanilla's {@link Shearable} where the target is
 * one: it can be sheared when ready, and shearing drops its items in the world (so none are returned).
 */
@dev.keystone.compat.StubRest
public interface IShearable {
    default boolean isShearable(Player player, ItemStack item, Level level, BlockPos pos) {
        return !(this instanceof Shearable s) || s.readyForShearing();
    }

    default List<ItemStack> onSheared(Player player, ItemStack item, Level level, BlockPos pos) {
        if (this instanceof Shearable s && level instanceof ServerLevel sl) s.shear(sl, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, item);
        return List.of();
    }

    default void spawnShearedDrop(ServerLevel level, BlockPos pos, ItemStack drop) { Block.popResource(level, pos, drop); }
}
