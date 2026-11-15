package dev.keystone.compat.mixin.neo;

import net.minecraft.network.Connection;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** NeoForge's getConnection() on server packet listeners (game and configuration phase). */
@Mixin(ServerCommonPacketListenerImpl.class)
abstract class ServerCommonListenerExtMixin {
    @Shadow @Final protected Connection connection;
    public Connection getConnection() { return connection; }
}
