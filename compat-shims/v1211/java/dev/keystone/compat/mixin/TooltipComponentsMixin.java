package dev.keystone.compat.mixin;

import dev.keystone.compat.neoforge.TooltipFactories;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vanilla item tooltips use tooltip component factories registered by NeoForge mods. */
@Mixin(GuiGraphics.class)
abstract class TooltipComponentsMixin {
    @Redirect(method = "lambda$renderTooltip$3", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;create(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;"))
    private static ClientTooltipComponent keystone$create(TooltipComponent c) { return TooltipFactories.create(c); }
}
