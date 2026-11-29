package dev.keystone.compat.mixin.neo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's BlockEntity.onChunkUnloaded, for each block entity of a chunk the server unloads. */
@Mixin(ServerLevel.class)
abstract class ChunkUnloadMixin {
    @Inject(method = "unload", at = @At("HEAD"))
    private void keystone$unload(LevelChunk chunk, CallbackInfo ci) { dev.keystone.compat.neoforge.BlockEntityLoads.unloaded(chunk); }
}
