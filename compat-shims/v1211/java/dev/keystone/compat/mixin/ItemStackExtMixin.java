package dev.keystone.compat.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** Methods NeoForge adds to ItemStack that converted mods call. */
@Mixin(ItemStack.class)
abstract class ItemStackExtMixin {
    public FoodProperties getFoodProperties(LivingEntity entity) { return ((ItemStack) (Object) this).get(DataComponents.FOOD); }
}
