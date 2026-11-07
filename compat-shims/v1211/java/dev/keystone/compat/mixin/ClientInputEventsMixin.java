package dev.keystone.compat.mixin;

import dev.keystone.compat.ScreenHooks;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** ScreenEvent.MouseScrolled for every screen. */
@Mixin(MouseHandler.class)
abstract class ClientInputEventsMixin {
    @Redirect(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
    private boolean keystone$scroll(Screen s, double x, double y, double sx, double sy) {
        if (ScreenHooks.scrolledPre(s, x, y, sx, sy)) return true;
        boolean r = s.mouseScrolled(x, y, sx, sy);
        if (!r) ScreenHooks.scrolledPost(s, x, y, sx, sy);
        return r;
    }
}
