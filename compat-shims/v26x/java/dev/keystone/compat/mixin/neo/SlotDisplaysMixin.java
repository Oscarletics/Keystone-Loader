package dev.keystone.compat.mixin.neo;

import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplays;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Register NeoForge fluid slot-display types while the SLOT_DISPLAY registry is still open. */
@Mixin(SlotDisplays.class)
abstract class SlotDisplaysMixin {
    /** Through 26.3, {@code bootstrap} returns the type it registered and takes a {@link Registry}. */
    @Inject(method = "bootstrap(Lnet/minecraft/core/Registry;)Lnet/minecraft/world/item/crafting/display/SlotDisplay$Type;", at = @At("RETURN"), require = 0)
    private static void keystone$fluidSlotDisplays(Registry<SlotDisplay.Type<?>> reg, CallbackInfoReturnable<SlotDisplay.Type<?>> cir) {
        net.neoforged.neoforge.common.NeoForgeMod.keystone$registerFluidSlotDisplays(reg);
    }

    /** 26.4 takes a {@link WritableRegistry} and returns void. */
    @Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("RETURN"), require = 0)
    private static void keystone$fluidSlotDisplays264(WritableRegistry<SlotDisplay.Type<?>> reg, CallbackInfo ci) {
        net.neoforged.neoforge.common.NeoForgeMod.keystone$registerFluidSlotDisplays(reg);
    }
}
