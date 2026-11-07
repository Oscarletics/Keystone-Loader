package dev.keystone.compat.mixin;

import dev.keystone.compat.ScreenHooks;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** ScreenEvent key and character events, posted where vanilla hands keyboard input to the open screen (as NeoForge does). */
@Mixin(KeyboardHandler.class)
abstract class KeyboardEventsMixin {
    @Redirect(method = "lambda$keyPress$5", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;keyPressed(III)Z"))
    private static boolean keystone$keyPressed(Screen s, int k, int sc, int m) {
        if (ScreenHooks.keyPressedPre(s, k, sc, m)) return true;
        return s.keyPressed(k, sc, m) || ScreenHooks.keyPressedPost(s, k, sc, m);
    }
    @Redirect(method = "lambda$keyPress$5", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;keyReleased(III)Z"))
    private static boolean keystone$keyReleased(Screen s, int k, int sc, int m) {
        if (ScreenHooks.keyReleasedPre(s, k, sc, m)) return true;
        return s.keyReleased(k, sc, m) || ScreenHooks.keyReleasedPost(s, k, sc, m);
    }
    @Redirect(method = {"lambda$charTyped$6", "lambda$charTyped$7"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/events/GuiEventListener;charTyped(CI)Z"))
    private static boolean keystone$char(GuiEventListener l, char c, int m) {
        if (!(l instanceof Screen s)) return l.charTyped(c, m);
        if (ScreenHooks.charPre(s, c, m)) return true;
        boolean r = s.charTyped(c, m);
        if (!r) ScreenHooks.charPost(s, c, m);
        return r;
    }
}
