package dev.keystone.compat.mixin;

import com.mojang.authlib.GameProfile;
import java.time.Instant;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fabric ClientReceiveMessageEvents. */
@Mixin(ChatListener.class)
abstract class FabricChatReceiveMixin {
    @Shadow public abstract void handleSystemMessage(Component message, boolean overlay);
    @Unique private static final ThreadLocal<Boolean> keystone$modified = new ThreadLocal<>();

    @Inject(method = "showMessageToPlayer", at = @At("HEAD"), cancellable = true)
    private void keystone$chat(ChatType.Bound bound, PlayerChatMessage msg, Component decorated, GameProfile sender, boolean onlyShowSecure, Instant time, CallbackInfoReturnable<Boolean> cir) {
        if (!ClientReceiveMessageEvents.ALLOW_CHAT.invoker().allowReceiveChatMessage(decorated, msg, sender, bound, time)) {
            ClientReceiveMessageEvents.CHAT_CANCELED.invoker().onReceiveChatMessageCanceled(decorated, msg, sender, bound, time);
            cir.setReturnValue(false);
            return;
        }
        ClientReceiveMessageEvents.CHAT.invoker().onReceiveChatMessage(decorated, msg, sender, bound, time);
    }

    @Inject(method = "handleDisguisedChatMessage", at = @At("HEAD"), cancellable = true)
    private void keystone$disguised(Component message, ChatType.Bound bound, CallbackInfo ci) {
        Component decorated = bound.decorate(message);
        Instant now = Instant.now();
        if (!ClientReceiveMessageEvents.ALLOW_CHAT.invoker().allowReceiveChatMessage(decorated, null, null, bound, now)) {
            ClientReceiveMessageEvents.CHAT_CANCELED.invoker().onReceiveChatMessageCanceled(decorated, null, null, bound, now);
            ci.cancel();
            return;
        }
        ClientReceiveMessageEvents.CHAT.invoker().onReceiveChatMessage(decorated, null, null, bound, now);
    }

    @Inject(method = "handleSystemMessage", at = @At("HEAD"), cancellable = true)
    private void keystone$game(Component message, boolean overlay, CallbackInfo ci) {
        if (keystone$modified.get() != null) return; // the re-call with the modified message
        if (!ClientReceiveMessageEvents.ALLOW_GAME.invoker().allowReceiveGameMessage(message, overlay)) {
            ClientReceiveMessageEvents.GAME_CANCELED.invoker().onReceiveGameMessageCanceled(message, overlay);
            ci.cancel();
            return;
        }
        Component m = ClientReceiveMessageEvents.MODIFY_GAME.invoker().modifyReceivedGameMessage(message, overlay);
        ClientReceiveMessageEvents.GAME.invoker().onReceiveGameMessage(m, overlay);
        if (m != message) {
            ci.cancel();
            keystone$modified.set(Boolean.TRUE);
            try { handleSystemMessage(m, overlay); } finally { keystone$modified.remove(); }
        }
    }
}
