package dev.keystone.compat.mixin;

import dev.keystone.compat.ClientGameHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftClientMixin {
    /** Fabric runs client entrypoints here, early in the constructor (before the window exists); some mods (Sodium) rely on it. */
    @Inject(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;gameDirectory:Ljava/io/File;", opcode = org.objectweb.asm.Opcodes.PUTFIELD, shift = At.Shift.AFTER)) // not26x
    // 26.x sets the user after the game directory; mods read it in their client entrypoint (JEI's config per player)
//26x     @Inject(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;user:Lnet/minecraft/client/User;", opcode = org.objectweb.asm.Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void keystone$earlyClient(CallbackInfo ci) { dev.keystone.loader.compat.CompatSupport.runPhase("client", "fabric"); }

    @Inject(method = "run", at = @At("HEAD"))
    private void keystone$started(CallbackInfo ci) { dev.keystone.compat.GameHooks.clientStarted(); }

    @Inject(method = "tick", at = @At("HEAD"))
    private void keystone$tickStart(CallbackInfo ci) { ClientGameHooks.tickStart((Minecraft) (Object) this); }

    @Inject(method = "tick", at = @At("TAIL"))
    private void keystone$tickEnd(CallbackInfo ci) { ClientGameHooks.tickEnd((Minecraft) (Object) this); }

    @Inject(method = "stop", at = @At("HEAD"))
    private void keystone$stopping(CallbackInfo ci) { ClientGameHooks.stopping((Minecraft) (Object) this); }
}
