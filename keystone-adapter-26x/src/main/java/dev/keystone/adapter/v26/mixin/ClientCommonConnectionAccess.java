package dev.keystone.adapter.v26.mixin;

import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Parent-declared {@code connection} field; child mixins cannot @Shadow it. */
@Mixin(ClientCommonPacketListenerImpl.class)
public interface ClientCommonConnectionAccess {
    @Accessor("connection")
    Connection keystone$connection();
}
