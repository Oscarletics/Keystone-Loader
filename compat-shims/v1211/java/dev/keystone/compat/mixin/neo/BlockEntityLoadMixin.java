package dev.keystone.compat.mixin.neo;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Queues NeoForge's BlockEntity.onLoad for block entities registered in a loaded chunk (see BlockEntityLoads). The
 * ticker update is the one step shared by placing a block entity (addAndRegisterBlockEntity) and loading a chunk from
 * disk (registerAllBlockEntitiesAfterLevelLoad); BlockEntityLoads runs onLoad once per block entity.
 */
@Mixin(LevelChunk.class)
abstract class BlockEntityLoadMixin {
    @Inject(method = "updateBlockEntityTicker", at = @At("HEAD"))
    private void keystone$added(BlockEntity be, CallbackInfo ci) { dev.keystone.compat.neoforge.BlockEntityLoads.added(be); }
}
