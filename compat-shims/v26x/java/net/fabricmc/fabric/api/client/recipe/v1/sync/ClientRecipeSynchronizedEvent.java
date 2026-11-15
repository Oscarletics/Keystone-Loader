package net.fabricmc.fabric.api.client.recipe.v1.sync;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.recipe.v1.sync.SynchronizedRecipes;
import net.minecraft.client.Minecraft;

/** Fired on the client when the synchronized recipes arrive (Keystone: from Keystone's own recipe sync payload; see RecipeSync). */
@FunctionalInterface
public interface ClientRecipeSynchronizedEvent {
    Event<ClientRecipeSynchronizedEvent> EVENT = EventFactory.createArrayBacked(ClientRecipeSynchronizedEvent.class,
        ls -> (mc, r) -> { for (ClientRecipeSynchronizedEvent l : ls) l.onRecipesSynchronized(mc, r); });
    void onRecipesSynchronized(Minecraft client, SynchronizedRecipes recipes);
}
