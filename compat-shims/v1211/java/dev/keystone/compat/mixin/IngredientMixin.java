package dev.keystone.compat.mixin;

import com.mojang.serialization.Codec;
import dev.keystone.compat.neoforge.CustomIngredients;
import dev.keystone.compat.neoforge.IngredientAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge custom ingredients: JSON {"type": ...} entries and their own matching. */
@Mixin(Ingredient.class)
abstract class IngredientMixin implements IngredientAccess {
    @Shadow @Final private Ingredient.Value[] values;

    @Override public Object[] keystone$values() { return values; }

    @Inject(method = "codec(Z)Lcom/mojang/serialization/Codec;", at = @At("RETURN"), cancellable = true)
    private static void keystone$custom(boolean allowEmpty, CallbackInfoReturnable<Codec<Ingredient>> cir) { cir.setReturnValue(CustomIngredients.wrapCodec(cir.getReturnValue())); }

    @Inject(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void keystone$test(ItemStack s, CallbackInfoReturnable<Boolean> cir) { Boolean r = CustomIngredients.test((Ingredient) (Object) this, s); if (r != null) cir.setReturnValue(r); }
}
