package dev.keystone.compat.mixin.neo;

import dev.keystone.compat.neoforge.EnumHooks;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Official NeoForge adds {@code isModded()}, {@code fallback()}, and forwards {@code firstPerson()}/{@code leftHand()}
 * to that fallback on ItemDisplayContext values registered through enumextensions.json (see EnumExtender).
 */
@Mixin(ItemDisplayContext.class)
public abstract class ItemDisplayContextMixin {
    @Inject(method = "firstPerson", at = @At("RETURN"), cancellable = true)
    private void keystone$firstPerson(CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) return;
        ItemDisplayContext fallback = (ItemDisplayContext) EnumHooks.displayContextFallback(this);
        if (fallback != null && fallback.firstPerson()) cir.setReturnValue(true);
    }

    @Inject(method = "leftHand", at = @At("RETURN"), cancellable = true)
    private void keystone$leftHand(CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) return;
        ItemDisplayContext fallback = (ItemDisplayContext) EnumHooks.displayContextFallback(this);
        if (fallback != null && fallback.leftHand()) cir.setReturnValue(true);
    }

    public boolean isModded() {
        return EnumHooks.displayContextIsModded(this);
    }

    public ItemDisplayContext fallback() {
        return (ItemDisplayContext) EnumHooks.displayContextFallback(this);
    }
}
