package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.ModsScreen;
import dev.keystone.adapter.v26.ClientGui;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Title screen: a "Mods" button next to Realms, and a Keystone line above the version text. */
@Mixin(TitleScreen.class)
abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void keystone$modsButton(CallbackInfo ci) {
        dev.keystone.adapter.v26.ClientNet26.onDisconnect();

        AbstractWidget realms = null;
        for (GuiEventListener l : children())
            if (l instanceof AbstractWidget w && w.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals("menu.online")) realms = w;
        Button mods;
        if (realms != null) { // split the Realms row in two, like other loaders do
            int half = (realms.getWidth() - 4) / 2;
            realms.setWidth(half);
            mods = Button.builder(Component.literal("Mods"), b -> ClientGui.setScreen(minecraft, new ModsScreen(this)))
                    .bounds(realms.getX() + half + 4, realms.getY(), realms.getWidth(), 20).build();
        } else {
            mods = Button.builder(Component.literal("Mods"), b -> ClientGui.setScreen(minecraft, new ModsScreen(this))).bounds(width / 2 - 100, height / 4 + 120, 200, 20).build();
        }
        addRenderableWidget(mods);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("TAIL"), require = 0)
    private void keystone$brand(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        keystone$drawBrand(g);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"), require = 0)
    private void keystone$brand264(GuiGraphicsExtractor g, CallbackInfo ci) {
        keystone$drawBrand(g);
    }

    private void keystone$drawBrand(GuiGraphicsExtractor g) {
        int n = KeystoneLoader.mods().size();
        g.text(font, "Keystone " + KeystoneLoader.VERSION + " (" + n + " mod" + (n == 1 ? "" : "s") + ")", 2, height - 20, 0xFFFFFFFF);
    }
}
