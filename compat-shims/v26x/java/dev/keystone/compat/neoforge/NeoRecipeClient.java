package dev.keystone.compat.neoforge;

import dev.keystone.loader.KeystoneLoader;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Posts {@link RecipesReceivedEvent} after login so JEI and other recipe clients start on time.
 * A later pass should send official {@code neoforge:recipe_content} from the server (CommonHooks.sendRecipes).
 */
public final class NeoRecipeClient {
    private NeoRecipeClient() {}

    public static void onLogin() {
        Minecraft mc = Minecraft.getInstance();
        try {
            var server = mc.getSingleplayerServer();
            if (server == null) {
                KeystoneLoader.log("RecipesReceivedEvent skipped: no integrated server (need RecipeContentPayload for remote)");
                return;
            }
            RecipeMap map = fromRecipes(server.getRecipeManager().getRecipes());
            Set<RecipeType<?>> types = new HashSet<>();
            for (var h : map.values()) types.add(h.value().getType());
            NeoForge.EVENT_BUS.post(new RecipesReceivedEvent(types, map));
            KeystoneLoader.log("Posted RecipesReceivedEvent (" + map.values().size() + " recipes, " + types.size() + " types)");
        } catch (Throwable t) {
            KeystoneLoader.log("RecipesReceivedEvent failed: " + t);
        }
    }

    public static RecipeMap fromRecipes(java.util.Collection<RecipeHolder<?>> recipes) {
        var byType = com.google.common.collect.ImmutableMultimap.<RecipeType<?>, RecipeHolder<?>>builder();
        var byKey = com.google.common.collect.ImmutableMap.<net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>>, RecipeHolder<?>>builder();
        for (var h : recipes) {
            byType.put(h.value().getType(), h);
            byKey.put(h.id(), h);
        }
        try {
            var ctor = RecipeMap.class.getDeclaredConstructor(com.google.common.collect.Multimap.class, java.util.Map.class);
            ctor.setAccessible(true);
            return ctor.newInstance(byType.build(), byKey.build());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("RecipeMap constructor", e);
        }
    }
}
