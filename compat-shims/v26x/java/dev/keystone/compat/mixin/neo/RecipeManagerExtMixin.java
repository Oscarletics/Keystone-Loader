package dev.keystone.compat.mixin.neo;

import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** NeoForge's RecipeManager.recipeMap(): the server's loaded recipes. */
@Mixin(RecipeManager.class)
abstract class RecipeManagerExtMixin implements dev.keystone.compat.neoforge.RecipeManagerAccess {
    @Shadow private RecipeMap recipes;
    public RecipeMap recipeMap() { return recipes; }
}
