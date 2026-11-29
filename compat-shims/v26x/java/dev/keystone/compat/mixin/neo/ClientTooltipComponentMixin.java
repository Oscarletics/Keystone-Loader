package dev.keystone.compat.mixin.neo;

import dev.keystone.compat.neoforge.TooltipFactories;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vanilla {@code ClientTooltipComponent.create} consults factories registered by NeoForge mods, and skips unknown types. */
@Mixin(ClientTooltipComponent.class)
interface ClientTooltipComponentMixin {
    @Inject(method = "create(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;", at = @At("HEAD"), cancellable = true)
    private static void keystone$create(TooltipComponent c, CallbackInfoReturnable<ClientTooltipComponent> cir) {
        ClientTooltipComponent made = TooltipFactories.lookup(c);
        if (made != null) { cir.setReturnValue(made); return; }
        if (c instanceof ClientTooltipComponent existing) { cir.setReturnValue(existing); return; }
        cir.setReturnValue(TooltipFactories.unknown(c));
    }
}
