package dev.keystone.compat.mixin;

import java.util.List;
import java.util.Map;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.client.RecipeBookManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge 1.21.1 ClientRecipeBook patch: recipes of non-vanilla types are categorised by the finders registered
 * through RegisterRecipeBookCategoriesEvent, and search tabs aggregate the registered categories
 * (NeoForge replaces RecipeBookCategories.AGGREGATE_CATEGORIES with RecipeBookManager.getAggregateCategories()).
 */
@Mixin(ClientRecipeBook.class)
public abstract class ClientRecipeBookMixin {
    @Inject(method = "getCategory", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void keystone$findCategory(RecipeHolder<?> holder, CallbackInfoReturnable<RecipeBookCategories> cir) {
        RecipeType<?> t = holder.value().getType();
        if (t == RecipeType.CRAFTING || t == RecipeType.SMELTING || t == RecipeType.BLASTING || t == RecipeType.SMOKING
                || t == RecipeType.STONECUTTING || t == RecipeType.CAMPFIRE_COOKING || t == RecipeType.SMITHING) return;
        RecipeBookCategories c = RecipeBookManager.findCategories((RecipeType) t, (RecipeHolder) holder);
        if (c != null) cir.setReturnValue(c);
    }

    @Redirect(method = "setupCollections", at = @At(value = "FIELD", target = "Lnet/minecraft/client/RecipeBookCategories;AGGREGATE_CATEGORIES:Ljava/util/Map;"))
    private Map<RecipeBookCategories, List<RecipeBookCategories>> keystone$aggregates() {
        return RecipeBookManager.initialized() ? RecipeBookManager.getAggregateCategories() : RecipeBookCategories.AGGREGATE_CATEGORIES;
    }
}
