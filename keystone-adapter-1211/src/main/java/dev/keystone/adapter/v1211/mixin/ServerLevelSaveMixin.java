package dev.keystone.adapter.v1211.mixin;

import dev.keystone.adapter.v1211.WorldData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flushes Keystone world data when the dimension is saved. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelSaveMixin {
    @Inject(method = "save", at = @At("RETURN"))
    private void keystone$saveWorldData(ProgressListener listener, boolean flush, boolean skipChunks, CallbackInfo ci) {
        WorldData.save((ServerLevel) (Object) this);
    }
}
