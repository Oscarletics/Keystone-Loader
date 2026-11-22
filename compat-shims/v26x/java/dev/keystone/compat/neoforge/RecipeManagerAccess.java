package dev.keystone.compat.neoforge;

import net.minecraft.world.item.crafting.RecipeMap;

/** Access to NeoForge's {@code RecipeManager.recipeMap()} added by {@code RecipeManagerExtMixin}. */
public interface RecipeManagerAccess {
    RecipeMap recipeMap();
}
