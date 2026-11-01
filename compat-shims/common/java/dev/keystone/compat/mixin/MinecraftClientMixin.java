package dev.keystone.compat.mixin;

import dev.keystone.compat.ClientGameHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftClientMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void keystone$tickStart(CallbackInfo ci) { ClientGameHooks.tickStart((Minecraft) (Object) this); }

    @Inject(method = "tick", at = @At("TAIL"))
    private void keystone$tickEnd(CallbackInfo ci) { ClientGameHooks.tickEnd((Minecraft) (Object) this); }

    @Inject(method = "stop", at = @At("HEAD"))
    private void keystone$stopping(CallbackInfo ci) { ClientGameHooks.stopping((Minecraft) (Object) this); }
}
