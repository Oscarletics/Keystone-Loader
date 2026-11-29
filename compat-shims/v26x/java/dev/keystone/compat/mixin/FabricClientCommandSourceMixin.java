package dev.keystone.compat.mixin;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** The client's suggestion provider is the source of Fabric client commands (as in Fabric API). */
@Mixin(ClientSuggestionProvider.class)
abstract class FabricClientCommandSourceMixin implements FabricClientCommandSource {
    @Shadow @Final private Minecraft minecraft;
    @Override public void sendFeedback(Component message) { minecraft.gui.hud.getChat().addClientSystemMessage(message); }
    @Override public void sendError(Component message) { sendFeedback(Component.empty().append(message).withStyle(ChatFormatting.RED)); }
    @Override public Minecraft getClient() { return minecraft; }
    @Override public LocalPlayer getPlayer() { return minecraft.player; }
    @Override public ClientLevel getLevel() { return minecraft.level; }
    @Override public boolean attended() { return true; }
}
