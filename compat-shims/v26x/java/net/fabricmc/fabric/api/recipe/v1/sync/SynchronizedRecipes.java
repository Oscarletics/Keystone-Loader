package net.fabricmc.fabric.api.recipe.v1.sync;

import java.util.Collection;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** The recipes synchronized to the client (those whose serializer was passed to RecipeSynchronization). */
public interface SynchronizedRecipes {
    <I extends RecipeInput, T extends Recipe<I>> Stream<RecipeHolder<T>> getAllMatches(RecipeType<T> type, I input, Level level);
    <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> getAllOfType(RecipeType<T> type);
    default <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> getFirstMatch(RecipeType<T> type, I input, Level level, ResourceKey<Recipe<?>> hint) {
        RecipeHolder<?> h = hint == null ? null : get(hint);
        if (h != null && h.value().getType() == type) {
            @SuppressWarnings("unchecked") RecipeHolder<T> t = (RecipeHolder<T>) h;
            if (t.value().matches(input, level)) return Optional.of(t);
        }
        return getFirstMatch(type, input, level);
    }
    default <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> getFirstMatch(RecipeType<T> type, I input, Level level, RecipeHolder<T> hint) {
        if (hint != null && hint.value().matches(input, level)) return Optional.of(hint);
        return getFirstMatch(type, input, level);
    }
    <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> getFirstMatch(RecipeType<T> type, I input, Level level);
    RecipeHolder<?> get(ResourceKey<Recipe<?>> key);
    @SuppressWarnings("unchecked")
    default <T extends Recipe<?>> RecipeHolder<T> get(RecipeType<T> type, ResourceKey<Recipe<?>> key) {
        RecipeHolder<?> h = get(key);
        return h != null && h.value().getType() == type ? (RecipeHolder<T>) h : null;
    }
    Collection<RecipeHolder<?>> recipes();
}
