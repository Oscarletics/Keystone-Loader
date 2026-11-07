package net.neoforged.neoforge.client;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.client.event.RegisterRecipeBookCategoriesEvent;

/** Keystone shim of NeoForge 1.21.1 RecipeBookManager; filled by {@link #init} from RegisterRecipeBookCategoriesEvent. */
public final class RecipeBookManager {
    private static final Map<RecipeBookCategories, List<RecipeBookCategories>> AGGREGATE_CATEGORIES = new HashMap<>();
    private static final Map<RecipeBookType, List<RecipeBookCategories>> TYPE_CATEGORIES = new HashMap<>();
    private static final Map<RecipeType<?>, Function<RecipeHolder<?>, RecipeBookCategories>> RECIPE_CATEGORY_LOOKUPS = new HashMap<>();
    private static final Map<RecipeBookCategories, List<RecipeBookCategories>> AGGREGATE_CATEGORIES_VIEW = Collections.unmodifiableMap(AGGREGATE_CATEGORIES);
    private static boolean initialized;

    private RecipeBookManager() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends Recipe<?>> RecipeBookCategories findCategories(RecipeType<T> type, RecipeHolder<T> recipe) {
        Function lookup = RECIPE_CATEGORY_LOOKUPS.get(type);
        return lookup != null ? (RecipeBookCategories) lookup.apply(recipe) : null;
    }

    /** Vanilla aggregates plus registered ones (NeoForge patches RecipeBookCategories.AGGREGATE_CATEGORIES to this). */
    public static Map<RecipeBookCategories, List<RecipeBookCategories>> getAggregateCategories() {
        return AGGREGATE_CATEGORIES_VIEW;
    }

    public static List<RecipeBookCategories> getCustomCategoriesOrEmpty(RecipeBookType recipeBookType) {
        return TYPE_CATEGORIES.getOrDefault(recipeBookType, List.of());
    }

    public static boolean initialized() { return initialized; }

    /** Creates the event over fresh maps; {@link #finish} publishes them after it was posted to every mod. */
    public static Pending begin() {
        Map<RecipeBookCategories, ImmutableList<RecipeBookCategories>> agg = new HashMap<>(ImmutableMap.of(
                RecipeBookCategories.CRAFTING_SEARCH, ImmutableList.of(RecipeBookCategories.CRAFTING_EQUIPMENT, RecipeBookCategories.CRAFTING_BUILDING_BLOCKS, RecipeBookCategories.CRAFTING_MISC, RecipeBookCategories.CRAFTING_REDSTONE),
                RecipeBookCategories.FURNACE_SEARCH, ImmutableList.of(RecipeBookCategories.FURNACE_FOOD, RecipeBookCategories.FURNACE_BLOCKS, RecipeBookCategories.FURNACE_MISC),
                RecipeBookCategories.BLAST_FURNACE_SEARCH, ImmutableList.of(RecipeBookCategories.BLAST_FURNACE_BLOCKS, RecipeBookCategories.BLAST_FURNACE_MISC),
                RecipeBookCategories.SMOKER_SEARCH, ImmutableList.of(RecipeBookCategories.SMOKER_FOOD)));
        Map<RecipeBookType, ImmutableList<RecipeBookCategories>> types = new HashMap<>();
        Map<RecipeType<?>, Function<RecipeHolder<?>, RecipeBookCategories>> lookups = new HashMap<>();
        return new Pending(new RegisterRecipeBookCategoriesEvent(agg, types, lookups), agg, types, lookups);
    }

    public record Pending(RegisterRecipeBookCategoriesEvent event,
                          Map<RecipeBookCategories, ImmutableList<RecipeBookCategories>> agg,
                          Map<RecipeBookType, ImmutableList<RecipeBookCategories>> types,
                          Map<RecipeType<?>, Function<RecipeHolder<?>, RecipeBookCategories>> lookups) {
        public void finish() {
            AGGREGATE_CATEGORIES.clear(); AGGREGATE_CATEGORIES.putAll(agg);
            TYPE_CATEGORIES.clear(); TYPE_CATEGORIES.putAll(types);
            RECIPE_CATEGORY_LOOKUPS.clear(); RECIPE_CATEGORY_LOOKUPS.putAll(lookups);
            initialized = true;
        }
    }
}
