package dev.keystone.compat.neoforge;

import dev.keystone.loader.KeystoneLoader;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Posts {@link RecipesReceivedEvent} after an official {@code neoforge:recipe_content} payload, or as a
 * singleplayer fallback if the payload did not arrive (integrated server only).
 */
public final class NeoRecipeClient {
    private static final AtomicBoolean OFFICIAL = new AtomicBoolean();

    private NeoRecipeClient() {}

    /** Marks that the official payload was handled this session, so {@link #onLogin()} will not post again. */
    public static void markOfficial() { OFFICIAL.set(true); }

    public static void onLogout() { OFFICIAL.set(false); }

    public static void onLogin() {
        if (OFFICIAL.get()) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            var server = mc.getSingleplayerServer();
            if (server == null) {
                KeystoneLoader.log("RecipesReceivedEvent skipped: no RecipeContentPayload and no integrated server");
                return;
            }
            RecipeMap map = fromRecipes(server.getRecipeManager().getRecipes());
            Set<RecipeType<?>> types = new HashSet<>();
            for (var h : map.values()) types.add(h.value().getType());
            NeoForge.EVENT_BUS.post(new RecipesReceivedEvent(types, map));
            KeystoneLoader.log("Posted RecipesReceivedEvent from integrated server fallback (" + map.values().size()
                    + " recipes, " + types.size() + " types)");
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
