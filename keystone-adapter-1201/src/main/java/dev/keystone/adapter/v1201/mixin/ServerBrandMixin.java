package dev.keystone.adapter.v1201.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Server brand (shown in the client's F3 screen and crash reports). */
@Mixin(MinecraftServer.class)
abstract class ServerBrandMixin {
    @Inject(method = "getServerModName", at = @At("HEAD"), cancellable = true)
    private void keystone$brand(CallbackInfoReturnable<String> cir) { cir.setReturnValue("keystone"); }
}
