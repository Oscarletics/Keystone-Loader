package dev.keystone.compat.fabric;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;

/** Client half of Keystone's Fabric recipe sync: hello on join, the event when recipes arrive. */
final class RecipeSyncClient {
    private RecipeSyncClient() {}
    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(RecipeSync.Recipes.TYPE, (p, ctx) -> ctx.client().execute(() ->
            ClientRecipeSynchronizedEvent.EVENT.invoker().onRecipesSynchronized(ctx.client(), RecipeSync.of(p.recipes()))));
        ClientPlayConnectionEvents.JOIN.register((h, sender, mc) -> ClientPlayNetworking.send(new RecipeSync.Hello()));
    }
}
