package dev.keystone.compat.mixin.neo;

import net.minecraft.core.HolderSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Ingredient members NeoForge patches in. Keystone has no custom ingredients on 26.x, so every ingredient is a
 * vanilla one: isCustom() is false (getCustomIngredient() calls are answered null by the converter), as NeoForge answers for vanilla ingredients.
 */
@Mixin(Ingredient.class)
abstract class IngredientExtMixin {
    @Shadow @Final private HolderSet<Item> values;
    public HolderSet<Item> getValues() { return values; }
    public boolean isCustom() { return false; }
    public boolean isSimple() { return true; }
}
