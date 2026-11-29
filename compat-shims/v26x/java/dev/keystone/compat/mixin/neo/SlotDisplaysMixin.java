package dev.keystone.compat.mixin.neo;

import net.minecraft.core.Registry;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplays;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Register NeoForge fluid slot-display types while the SLOT_DISPLAY registry is still open. */
@Mixin(SlotDisplays.class)
abstract class SlotDisplaysMixin {
    @Inject(method = "bootstrap", at = @At("RETURN"))
    private static void keystone$fluidSlotDisplays(Registry<SlotDisplay.Type<?>> reg, CallbackInfoReturnable<SlotDisplay.Type<?>> cir) {
        net.neoforged.neoforge.common.NeoForgeMod.keystone$registerFluidSlotDisplays(reg);
    }
}
