package dev.keystone.adapter.v26.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.keystone.adapter.v26.Fx26;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void keystone$key(long window, int action, KeyEvent event, CallbackInfo ci) {
        String name;
        try { name = InputConstants.getKey(event).getName(); }
        catch (Throwable t) { name = ""; }
        if (Fx26.onKey(event.key(), action, event.modifiers(), name)) ci.cancel();
    }
}
