package dev.keystone.compat.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keystone's Fabric recipe sync: resend after /reload, forget players who leave. */
@Mixin(PlayerList.class)
abstract class FabricRecipeSyncPlayerListMixin {
    @Shadow @Final private MinecraftServer server;
    @Inject(method = "reloadResources", at = @At("TAIL"))
    private void keystone$resyncRecipes(CallbackInfo ci) { dev.keystone.compat.fabric.RecipeSync.sendAll(server); }
    @Inject(method = "remove", at = @At("HEAD"))
    private void keystone$forget(ServerPlayer p, CallbackInfo ci) { dev.keystone.compat.fabric.RecipeSync.forget(p); }
}
