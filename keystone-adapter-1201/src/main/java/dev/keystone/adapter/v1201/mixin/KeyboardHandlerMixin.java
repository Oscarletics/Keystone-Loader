package dev.keystone.adapter.v1201.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.keystone.adapter.v1201.Fx1201;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void keystone$key(long window, int key, int scancode, int action, int mods, CallbackInfo ci) {
        String name;
        try { name = InputConstants.getKey(key, scancode).getName(); }
        catch (Throwable t) { name = ""; }
        if (Fx1201.onKey(key, action, mods, name)) ci.cancel();
    }
}
