package dev.keystone.compat.mixin;

import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;

/** 1.20.1: nothing yet (NeoForge custom ingredients are a 1.21.1 feature). */
@Mixin(Ingredient.class)
abstract class IngredientMixin {}
