package dev.keystone.adapter.v1211.mixin;

import dev.keystone.adapter.v1211.Biomes1211;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies biome modifications before the levels exist and refreshes generators after. */
@Mixin(MinecraftServer.class)
public abstract class ServerCreateLevelsMixin {
    @Inject(method = "createLevels", at = @At("HEAD"))
    private void keystone$biomes(CallbackInfo ci) {
        Biomes1211.apply((MinecraftServer) (Object) this);
    }

    @Inject(method = "createLevels", at = @At("RETURN"))
    private void keystone$refresh(CallbackInfo ci) {
        for (ServerLevel l : ((MinecraftServer) (Object) this).getAllLevels()) Biomes1211.refresh(l);
    }
}
