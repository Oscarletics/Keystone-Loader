package dev.keystone.compat.mixin;

import dev.keystone.compat.GameHooks;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(method = "runServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;initServer()Z"))
    private void keystone$starting(CallbackInfo ci) { GameHooks.serverStarting((MinecraftServer) (Object) this); }

    @Inject(method = "runServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;initServer()Z", shift = At.Shift.AFTER))
    private void keystone$started(CallbackInfo ci) { GameHooks.serverStarted((MinecraftServer) (Object) this); }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void keystone$stopping(CallbackInfo ci) { GameHooks.serverStopping((MinecraftServer) (Object) this); }

    @Inject(method = "stopServer", at = @At("TAIL"))
    private void keystone$stopped(CallbackInfo ci) { GameHooks.serverStopped((MinecraftServer) (Object) this); }

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void keystone$tickStart(BooleanSupplier b, CallbackInfo ci) { GameHooks.serverTickStart((MinecraftServer) (Object) this); }

    @Inject(method = "tickServer", at = @At("TAIL"))
    private void keystone$tickEnd(BooleanSupplier b, CallbackInfo ci) { GameHooks.serverTickEnd((MinecraftServer) (Object) this); }
}
