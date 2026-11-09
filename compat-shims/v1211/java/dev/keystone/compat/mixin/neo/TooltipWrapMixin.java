package dev.keystone.compat.mixin.neo;

import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * As NeoForge does, item/text tooltips go through ClientHooks.gatherTooltipComponents: long lines are wrapped when the
 * tooltip fits on neither side of the cursor, and mod tooltip components use their registered factories. Only when
 * NeoForge mods are loaded; otherwise vanilla's path runs unchanged.
 */
@Mixin(GuiGraphics.class)
abstract class TooltipWrapMixin {
    @Shadow public abstract int guiWidth();
    @Shadow public abstract int guiHeight();
    @Shadow private void renderTooltipInternal(Font font, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner) {}

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;II)V", at = @At("HEAD"), cancellable = true)
    private void keystone$wrap(Font font, List<Component> lines, Optional<TooltipComponent> image, int x, int y, CallbackInfo ci) {
        if (dev.keystone.compat.neoforge.NeoForgeRuntime.containers().isEmpty()) return;
        renderTooltipInternal(font, ClientHooks.gatherTooltipComponents(ItemStack.EMPTY, lines, image, x, guiWidth(), guiHeight(), font), x, y, DefaultTooltipPositioner.INSTANCE);
        ci.cancel();
    }
}
