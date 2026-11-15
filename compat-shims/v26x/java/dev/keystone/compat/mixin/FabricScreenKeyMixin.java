package dev.keystone.compat.mixin;

import dev.keystone.compat.fabric.ScreenHooks;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fabric ScreenKeyboardEvents. */
@Mixin(KeyboardHandler.class)
abstract class FabricScreenKeyMixin {
    @Redirect(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z"))
    private boolean keystone$press(Screen s, KeyEvent e) { return ScreenHooks.keyPressed(s, e); }
    @Redirect(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;keyReleased(Lnet/minecraft/client/input/KeyEvent;)Z"))
    private boolean keystone$release(Screen s, KeyEvent e) { return ScreenHooks.keyReleased(s, e); }
    @Redirect(method = "charTyped", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;charTyped(Lnet/minecraft/client/input/CharacterEvent;)Z"))
    private boolean keystone$char(Screen s, CharacterEvent e) { return ScreenHooks.charTyped(s, e); }
}
