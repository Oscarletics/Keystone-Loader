package dev.keystone.adapter.v1211.mixin;

import dev.keystone.adapter.v1211.Net1211;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void keystone$join(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        Net1211.onPlayerJoin(player);
        dev.keystone.compat.GameHooks.playerJoin(player);
        dev.keystone.adapter.v1211.Hooks.onPlayerJoin(player);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void keystone$leave(ServerPlayer player, CallbackInfo ci) {
        dev.keystone.adapter.v1211.Hooks.onPlayerLeave(player);
    }
}
