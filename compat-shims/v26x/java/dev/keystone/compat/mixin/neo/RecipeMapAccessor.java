package dev.keystone.compat.mixin.neo;

import com.google.common.collect.Multimap;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Access the private RecipeMap constructor so we can build a map from a recipe list (NeoForge's createClient). */
@Mixin(RecipeMap.class)
public interface RecipeMapAccessor {
    @Invoker("<init>")
    static RecipeMap keystone$new(Multimap<RecipeType<?>, RecipeHolder<?>> byType, Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey) {
        throw new AssertionError();
    }
}
