package dev.keystone.compat.mixin;

import dev.keystone.compat.neoforge.EnumHooks;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.RecipeBookManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge 1.21.1 RecipeBookCategories patch: getCategories' (exhaustive, MatchException-throwing) switch gains a
 * default branch returning the categories registered for a modded RecipeBookType, and getIconItems uses the
 * itemIconsSupplier given to the NeoForge Supplier constructor (see EnumExtender/EnumHooks).
 */
@Mixin(RecipeBookCategories.class)
public abstract class RecipeBookCategoriesMixin {
    private static final int KEYSTONE_VANILLA_BOOK_TYPES = 4; // CRAFTING, FURNACE, BLAST_FURNACE, SMOKER

    @Inject(method = "getCategories", at = @At("HEAD"), cancellable = true)
    private static void keystone$customCategories(RecipeBookType type, CallbackInfoReturnable<List<RecipeBookCategories>> cir) {
        if (type.ordinal() >= KEYSTONE_VANILLA_BOOK_TYPES) cir.setReturnValue(RecipeBookManager.getCustomCategoriesOrEmpty(type));
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "getIconItems", at = @At("HEAD"), cancellable = true)
    private void keystone$suppliedIcons(CallbackInfoReturnable<List<ItemStack>> cir) {
        Supplier<?> icons = EnumHooks.recipeBookIcons(this);
        if (icons != null) cir.setReturnValue((List<ItemStack>) icons.get());
    }
}
