package dev.keystone.compat.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric ClientRecipeSynchronizedEvent after the recipe update packet (join and /reload), in singleplayer. */
@Mixin(ClientPacketListener.class)
abstract class ClientRecipeSyncMixin {
    @Inject(method = "handleUpdateRecipes", at = @At("TAIL"))
    private void keystone$fabricRecipeSync(ClientboundUpdateRecipesPacket p, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isSameThread()) return; // the packet handler re-runs itself on the main thread
        MinecraftServer s = mc.getSingleplayerServer();
        if (s == null) return;
        net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent.EVENT.invoker()
            .onRecipesSynchronized(mc, dev.keystone.compat.fabric.RecipeSync.of(s.getRecipeManager()));
    }
}
