package dev.keystone.compat.mixin.neo;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** openMenu with NeoForge extra data sends one open-menu payload carrying the data instead of vanilla's packet. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerOpenMenuMixin {
    @Redirect(method = "openMenu", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void keystone$open(ServerGamePacketListenerImpl c, Packet<?> packet) {
        if (!(packet instanceof ClientboundOpenScreenPacket o) || !dev.keystone.compat.neoforge.MenuData.sendOpen((ServerPlayer) (Object) this, o)) c.send(packet);
    }
}
