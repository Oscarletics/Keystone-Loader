package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.model.data.ModelData;

/**
 * Partial 26.x BlockGetter extension. {@code getModelData} reads the block entity's model data so
 * custom blockstate models (backpacks, etc.) can tessellate. Remaining members are stubs.
 */
@dev.keystone.compat.StubRest
public interface IBlockGetterExtension {
    default ModelData getModelData(BlockPos pos) {
        if (this instanceof BlockGetter getter) {
            BlockEntity be = getter.getBlockEntity(pos);
            if (be instanceof IBlockEntityExtension ext) return ext.getModelData();
        }
        return ModelData.EMPTY;
    }
}
