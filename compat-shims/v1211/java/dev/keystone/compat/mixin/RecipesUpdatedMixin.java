package dev.keystone.compat.mixin;

import dev.keystone.compat.ScreenHooks;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** RecipesUpdatedEvent once the client has the server's recipes. */
@Mixin(ClientPacketListener.class)
abstract class RecipesUpdatedMixin {
    @Shadow public abstract RecipeManager getRecipeManager();
    @Inject(method = "handleUpdateRecipes", at = @At("TAIL"))
    private void keystone$recipes(ClientboundUpdateRecipesPacket p, CallbackInfo ci) { ScreenHooks.recipesUpdated(getRecipeManager()); }
}
