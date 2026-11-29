package net.fabricmc.fabric.api.recipe.v1.sync;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * Fabric recipe sync: mods name the recipe serializers whose full recipes their client side needs (26.x clients only
 * get recipe-book data from vanilla). Keystone records them; see {@link dev.keystone.compat.fabric.RecipeSync}.
 */
public final class RecipeSynchronization {
    public static final Identifier RECIPE_SYNC_EVENT_PHASE = Identifier.fromNamespaceAndPath("fabric", "recipe_sync");
    static final Set<RecipeSerializer<?>> SERIALIZERS = ConcurrentHashMap.newKeySet();
    private RecipeSynchronization() {}
    public static void synchronizeRecipeSerializer(RecipeSerializer<?> serializer) { SERIALIZERS.add(serializer); dev.keystone.compat.fabric.RecipeSync.ensureRegistered(); }
    /** Keystone: the serializers registered so far. */
    public static Set<RecipeSerializer<?>> keystone$serializers() { return SERIALIZERS; }
}
