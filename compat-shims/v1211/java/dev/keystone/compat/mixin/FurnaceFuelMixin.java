package dev.keystone.compat.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.neoforged.neoforge.common.extensions.IItemExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Furnaces honour an item's own NeoForge getBurnTime override (mod fuel items). */
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceFuelMixin {
    @Inject(method = "getBurnDuration", at = @At("HEAD"), cancellable = true)
    private void keystone$burn(ItemStack s, CallbackInfoReturnable<Integer> cir) {
        if (s.isEmpty()) return;
        int t = ((IItemExtension) s.getItem()).getBurnTime(s, null);
        if (t >= 0) cir.setReturnValue(t);
    }
    @Inject(method = "isFuel", at = @At("HEAD"), cancellable = true)
    private static void keystone$isFuel(ItemStack s, CallbackInfoReturnable<Boolean> cir) {
        if (s.isEmpty()) return;
        int t = ((IItemExtension) s.getItem()).getBurnTime(s, null);
        if (t >= 0) cir.setReturnValue(t > 0);
    }
}
