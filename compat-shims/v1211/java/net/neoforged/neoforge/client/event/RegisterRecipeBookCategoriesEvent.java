package net.neoforged.neoforge.client.event;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Keystone shim matching NeoForge 1.21.1; posted on the mod bus during client setup. */
public class RegisterRecipeBookCategoriesEvent extends Event implements IModBusEvent {
    private final Map<RecipeBookCategories, ImmutableList<RecipeBookCategories>> aggregateCategories;
    private final Map<RecipeBookType, ImmutableList<RecipeBookCategories>> typeCategories;
    private final Map<RecipeType<?>, Function<RecipeHolder<?>, RecipeBookCategories>> recipeCategoryLookups;

    public RegisterRecipeBookCategoriesEvent(
            Map<RecipeBookCategories, ImmutableList<RecipeBookCategories>> aggregateCategories,
            Map<RecipeBookType, ImmutableList<RecipeBookCategories>> typeCategories,
            Map<RecipeType<?>, Function<RecipeHolder<?>, RecipeBookCategories>> recipeCategoryLookups) {
        this.aggregateCategories = aggregateCategories;
        this.typeCategories = typeCategories;
        this.recipeCategoryLookups = recipeCategoryLookups;
    }

    public void registerAggregateCategory(RecipeBookCategories category, List<RecipeBookCategories> others) {
        aggregateCategories.put(category, ImmutableList.copyOf(others));
    }

    public void registerBookCategories(RecipeBookType type, List<RecipeBookCategories> categories) {
        typeCategories.put(type, ImmutableList.copyOf(categories));
    }

    public void registerRecipeCategoryFinder(RecipeType<?> type, Function<RecipeHolder<?>, RecipeBookCategories> lookup) {
        recipeCategoryLookups.put(type, lookup);
    }
}
