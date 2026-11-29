package dev.keystone.compat.neoforge;

import dev.keystone.loader.KeystoneLoader;
import java.util.HashSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeHolder;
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
    private static volatile boolean codecsRegistered;
    private NeoForgePayloads() {}

    /** True after {@link #registerCodecs()} (26.3 NeoForge runtime). Sending those payloads earlier disconnects native-only clients. */
    public static boolean codecsRegistered() { return codecsRegistered; }

    public static void registerCodecs() {
        new PayloadRegistrar("1")
                .optional()
                .playToClient(RecipeContentPayload.TYPE, recipeContentCodec())
                .playToClient(SyncAttachmentsPayload.TYPE, SyncAttachmentsPayload.STREAM_CODEC)
                .configurationToClient(RegistryIdSyncPayload.TYPE, RegistryIdSyncPayload.STREAM_CODEC, (payload, ctx) -> {});
        codecsRegistered = true;
        KeystoneLoader.log("Registered official neoforge:recipe_content and neoforge:sync_attachments codecs");
        KeystoneLoader.log("Registered keystone:registry_ids configuration codec");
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

    /** Official codec, with per-recipe decode logging so a mid-list failure names the index. */
    private static StreamCodec<RegistryFriendlyByteBuf, RecipeContentPayload> recipeContentCodec() {
        var typesCodec = ByteBufCodecs.registry(Registries.RECIPE_TYPE).apply(ByteBufCodecs.collection(HashSet::new));
        return StreamCodec.of(
                (buf, value) -> RecipeContentPayload.STREAM_CODEC.encode(buf, value),
                buf -> {
                    int[] index = {0};
                    StreamCodec<RegistryFriendlyByteBuf, RecipeHolder<?>> logged = StreamCodec.of(
                            RecipeHolder.STREAM_CODEC::encode,
                            b -> {
                                int i = index[0]++;
                                int at = b.readerIndex();
                                try {
                                    return RecipeHolder.STREAM_CODEC.decode(b);
                                } catch (Throwable t) {
                                    KeystoneLoader.log("Failed to decode recipe " + i + " at byte " + at
                                            + " (readable=" + b.readableBytes() + "): " + t);
                                    t.printStackTrace();
                                    throw t;
                                }
                            });
                    var types = typesCodec.decode(buf);
                    var recipes = logged.apply(ByteBufCodecs.list()).decode(buf);
                    return new RecipeContentPayload(types, recipes);
                });
    }

}
