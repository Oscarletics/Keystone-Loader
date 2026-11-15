package dev.keystone.compat.fabric;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.fabricmc.fabric.api.recipe.v1.sync.SynchronizedRecipes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/**
 * Keystone's Fabric recipe sync. Fabric API sends the full recipes of the registered serializers to the client in a
 * custom payload; Keystone does not have that payload yet, so in singleplayer the client reads them from the
 * integrated server's recipe manager (same JVM), and on a remote server the event does not fire.
 */
public final class RecipeSync {
    private RecipeSync() {}

    public static SynchronizedRecipes of(RecipeManager manager) {
        Set<RecipeSerializer<?>> want = RecipeSynchronization.keystone$serializers();
        Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = new LinkedHashMap<>();
        for (RecipeHolder<?> h : manager.getRecipes()) if (want.contains(h.value().getSerializer())) byKey.put(h.id(), h);
        Collection<RecipeHolder<?>> all = Collections.unmodifiableCollection(byKey.values());
        return new SynchronizedRecipes() {
            @SuppressWarnings("unchecked")
            @Override public <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> getAllOfType(RecipeType<T> type) {
                return all.stream().filter(h -> h.value().getType() == type).map(h -> (RecipeHolder<T>) h).collect(Collectors.toList());
            }
            @Override public <I extends RecipeInput, T extends Recipe<I>> Stream<RecipeHolder<T>> getAllMatches(RecipeType<T> type, I input, Level level) {
                return this.<I, T>getAllOfType(type).stream().filter(h -> h.value().matches(input, level));
            }
            @Override public <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> getFirstMatch(RecipeType<T> type, I input, Level level) {
                return getAllMatches(type, input, level).findFirst();
            }
            @Override public RecipeHolder<?> get(ResourceKey<Recipe<?>> key) { return byKey.get(key); }
            @Override public Collection<RecipeHolder<?>> recipes() { return all; }
        };
    }
}
