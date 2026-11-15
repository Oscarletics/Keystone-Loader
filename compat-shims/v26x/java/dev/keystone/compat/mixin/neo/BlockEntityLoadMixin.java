package dev.keystone.compat.mixin.neo;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Queues NeoForge's BlockEntity.onLoad for block entities registered in a loaded chunk (see BlockEntityLoads). */
@Mixin(LevelChunk.class)
abstract class BlockEntityLoadMixin {
    @Inject(method = "addAndRegisterBlockEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;updateBlockEntityTicker(Lnet/minecraft/world/level/block/entity/BlockEntity;)V"))
    private void keystone$added(BlockEntity be, CallbackInfo ci) { dev.keystone.compat.neoforge.BlockEntityLoads.added(be); }
}
