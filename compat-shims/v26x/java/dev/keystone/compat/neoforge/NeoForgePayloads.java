package dev.keystone.compat.neoforge;

import dev.keystone.loader.KeystoneLoader;
import net.neoforged.neoforge.attachment.AttachmentSync;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.payload.RecipeContentPayload;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers official NeoForge play-phase payloads ({@code neoforge:recipe_content}, {@code neoforge:sync_attachments})
 * and their client handlers. Mod codecs are registered earlier on {@link RegisterPayloadHandlersEvent}.
 */
public final class NeoForgePayloads {
    private NeoForgePayloads() {}

    public static void registerCodecs() {
        new PayloadRegistrar("1")
                .optional()
                .playToClient(RecipeContentPayload.TYPE, RecipeContentPayload.STREAM_CODEC)
                .playToClient(SyncAttachmentsPayload.TYPE, SyncAttachmentsPayload.STREAM_CODEC);
        KeystoneLoader.log("Registered official neoforge:recipe_content and neoforge:sync_attachments codecs");
    }

    public static void registerClientHandlers() {
        NeoNet.clientHandler(RecipeContentPayload.TYPE, NeoForgePayloads::handleRecipes);
        NeoNet.clientHandler(SyncAttachmentsPayload.TYPE, AttachmentSync::handleClient);
        KeystoneLoader.log("Registered official RecipeContentPayload and SyncAttachmentsPayload client handlers");
    }

    private static void handleRecipes(RecipeContentPayload payload, IPayloadContext context) {
        var recipeMap = NeoRecipeClient.fromRecipes(payload.recipes());
        NeoRecipeClient.markOfficial();
        NeoForge.EVENT_BUS.post(new RecipesReceivedEvent(payload.recipeTypes(), recipeMap));
        KeystoneLoader.log("Received RecipeContentPayload (" + payload.recipes().size() + " recipes, "
                + payload.recipeTypes().size() + " types)");
    }
}
