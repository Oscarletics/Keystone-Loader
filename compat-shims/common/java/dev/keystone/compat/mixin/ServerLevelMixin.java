package dev.keystone.compat.mixin;

import dev.keystone.compat.GameHooks;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void keystone$tickStart(BooleanSupplier b, CallbackInfo ci) { GameHooks.worldTickStart((ServerLevel) (Object) this); }

    @Inject(method = "tick", at = @At("TAIL"))
    private void keystone$tickEnd(BooleanSupplier b, CallbackInfo ci) { GameHooks.worldTickEnd((ServerLevel) (Object) this); }
}
