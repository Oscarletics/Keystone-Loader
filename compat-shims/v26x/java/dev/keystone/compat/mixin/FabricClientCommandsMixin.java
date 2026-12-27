package dev.keystone.compat.mixin;

import dev.keystone.compat.fabric.ClientCommandHooks;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric client commands: registration on the server's command tree, execution before sending. */
@Mixin(ClientPacketListener.class)
abstract class FabricClientCommandsMixin {
    // 26.4 has no handleCommands. sendCommand still registers and runs client commands; suggestions are not merged.
    @Inject(method = "handleCommands", at = @At("TAIL"), require = 0)
    private void keystone$clientCommands(ClientboundCommandsPacket p, CallbackInfo ci) {
        if (net.minecraft.client.Minecraft.getInstance().isSameThread()) ClientCommandHooks.onCommandTree((ClientPacketListener) (Object) this);
    }
    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void keystone$runClientCommand(String command, CallbackInfo ci) { if (ClientCommandHooks.execute(command, true)) ci.cancel(); }
    @Inject(method = "sendUnattendedCommand", at = @At("HEAD"), cancellable = true)
    private void keystone$runUnattended(String command, Screen after, CallbackInfo ci) { if (ClientCommandHooks.execute(command, false)) ci.cancel(); }
}
