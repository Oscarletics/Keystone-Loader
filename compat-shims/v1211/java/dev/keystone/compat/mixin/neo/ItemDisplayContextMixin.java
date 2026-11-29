package dev.keystone.compat.mixin.neo;

import dev.keystone.compat.neoforge.EnumHooks;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Official NeoForge adds {@code isModded()}, {@code fallback()}, and forwards {@code firstPerson()} to that
 * fallback on ItemDisplayContext values registered through enumextensions.json (see EnumExtender).
 * 1.21.1 vanilla has no {@code leftHand()}; that method is added here. 26.x has it natively and uses a
 * separate mixin that injects into the vanilla method.
 */
@Mixin(ItemDisplayContext.class)
public abstract class ItemDisplayContextMixin {
    @Inject(method = "firstPerson", at = @At("RETURN"), cancellable = true)
    private void keystone$firstPerson(CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) return;
        ItemDisplayContext fallback = (ItemDisplayContext) EnumHooks.displayContextFallback(this);
        if (fallback != null && fallback.firstPerson()) cir.setReturnValue(true);
    }

    public boolean leftHand() {
        return isLeftHand((ItemDisplayContext) (Object) this);
    }

    private static boolean isLeftHand(ItemDisplayContext ctx) {
        if (ctx == null) return false;
        if (ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return true;
        return isLeftHand((ItemDisplayContext) EnumHooks.displayContextFallback(ctx));
    }

    public boolean isModded() {
        return EnumHooks.displayContextIsModded(this);
    }

    public ItemDisplayContext fallback() {
        return (ItemDisplayContext) EnumHooks.displayContextFallback(this);
    }
}
