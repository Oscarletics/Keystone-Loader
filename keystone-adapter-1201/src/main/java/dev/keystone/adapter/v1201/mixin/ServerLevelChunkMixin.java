package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.Hooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelChunkMixin {
    @Inject(method = "tickChunk", at = @At("HEAD"))
    private void keystone$tickChunk(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        Hooks.onChunkTick((ServerLevel) (Object) this, chunk);
    }

    @Inject(method = "unload", at = @At("HEAD"))
    private void keystone$unload(LevelChunk chunk, CallbackInfo ci) {
        Hooks.onChunkUnload((ServerLevel) (Object) this, chunk);
    }
}
