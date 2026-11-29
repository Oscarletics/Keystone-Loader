package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * NeoForge's BlockEntity methods; every BlockEntity implements this (BlockEntityAttachMixin). Keystone calls onLoad
 * (the tick after the block entity joins a loaded chunk) and onChunkUnloaded (server); model data is not supported, so
 * requestModelDataUpdate does nothing and getModelData is empty.
 */
public interface IBlockEntityExtension {
    private BlockEntity self() { return (BlockEntity) this; }
    default void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider lookup) {
        CompoundTag tag = pkt.getTag();
        if (!tag.isEmpty()) self().loadWithComponents(tag, lookup);
    }
    default void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookup) { self().loadWithComponents(tag, lookup); }
    /** @return a tag saved with the block entity (as "NeoForgeData") that mods can use freely */
    CompoundTag getPersistentData();
    default void onChunkUnloaded() {}
    default void onLoad() {}
    default void requestModelDataUpdate() {}
    default ModelData getModelData() { return ModelData.EMPTY; }
    default void invalidateCapabilities() {}
    default boolean hasCustomOutlineRendering(net.minecraft.world.entity.player.Player player) { return false; }
}
