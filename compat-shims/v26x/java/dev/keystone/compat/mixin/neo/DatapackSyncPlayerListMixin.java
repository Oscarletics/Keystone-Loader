package dev.keystone.compat.mixin.neo;

import net.neoforged.neoforge.attachment.AttachmentSync;
import dev.keystone.compat.neoforge.RecipeManagerAccess;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Official NeoForge datapack / recipe-content sync: post {@link OnDatapackSyncEvent} and send
 * {@code neoforge:recipe_content}, plus the initial attachment sync for the joining player.
 */
@Mixin(PlayerList.class)
abstract class DatapackSyncPlayerListMixin {
    @Shadow @Final private MinecraftServer server;

    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void keystone$datapackSync(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        // Official NeoForge payloads are only safe to send after registerCodecs().
        if (!dev.keystone.compat.neoforge.NeoForgePayloads.codecsRegistered()) return;
        OnDatapackSyncEvent event = NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent((PlayerList) (Object) this, player));
        CommonHooks.sendRecipes(player, event.getRecipeTypesToSend(), recipeMap());
        AttachmentSync.syncInitialForPlayer(player);
    }

    @Inject(method = "reloadResources", at = @At("TAIL"))
    private void keystone$datapackReload(CallbackInfo ci) {
        if (!dev.keystone.compat.neoforge.NeoForgePayloads.codecsRegistered()) return;
        OnDatapackSyncEvent event = NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent((PlayerList) (Object) this, null));
        RecipeMap map = recipeMap();
        for (ServerPlayer player : ((PlayerList) (Object) this).getPlayers()) {
            CommonHooks.sendRecipes(player, event.getRecipeTypesToSend(), map);
        }
    }

    private RecipeMap recipeMap() {
        RecipeManager manager = server.getRecipeManager();
        return manager instanceof RecipeManagerAccess access ? access.recipeMap() : RecipeMap.EMPTY;
    }
}
