
package dev.keystone.compat.mixin.neo;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts {@link net.neoforged.neoforge.client.event.ClientChatEvent} when the client is about to send a chat message. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerChatMixin {
    @ModifyVariable(method = "sendChat", at = @At("HEAD"), argsOnly = true)
    private String keystone$clientChat(String message) {
        return ClientHooks.onClientSendMessage(message);
    }

    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    private void keystone$cancelEmpty(String message, CallbackInfo ci) {
        if (message == null || message.isEmpty()) ci.cancel();
    }
}
