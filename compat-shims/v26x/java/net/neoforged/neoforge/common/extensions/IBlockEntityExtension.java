package net.neoforged.neoforge.common.extensions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.neoforged.neoforge.model.data.ModelData;

/**
 * NeoForge's BlockEntity methods; every BlockEntity implements this (BlockEntityAttachMixin). Keystone calls onLoad
 * (the tick after the block entity joins a loaded chunk) and onChunkUnloaded (server); model data is not supported, so
 * requestModelDataUpdate does nothing and getModelData is empty.
 */
public interface IBlockEntityExtension {
    private BlockEntity self() { return (BlockEntity) this; }
    default void onDataPacket(Connection net, ValueInput input) { self().loadWithComponents(input); }
    default void handleUpdateTag(ValueInput input) { self().loadWithComponents(input); }
    /** @return a tag saved with the block entity (as "NeoForgeData") that mods can use freely */
    CompoundTag getPersistentData();
    default void onChunkUnloaded() {}
    default void onLoad() {}
    default void requestModelDataUpdate() {}
    default ModelData getModelData() { return ModelData.EMPTY; }
    default void invalidateCapabilities() {}
    default void applyStructureRotation(Mirror mirror, Rotation rotation) {}
}
