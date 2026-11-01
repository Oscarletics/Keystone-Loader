package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.Net1201;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void keystone$join(Connection connection, ServerPlayer player, CallbackInfo ci) {
        Net1201.onPlayerJoin(player);
        dev.keystone.compat.GameHooks.playerJoin(player);
    }
}
