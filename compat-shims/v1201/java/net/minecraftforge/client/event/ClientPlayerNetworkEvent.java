package net.minecraftforge.client.event;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraftforge.eventbus.api.Event;
public abstract class ClientPlayerNetworkEvent extends Event {
    public LocalPlayer getPlayer() { return Minecraft.getInstance().player; }
    public MultiPlayerGameMode getMultiPlayerGameMode() { return Minecraft.getInstance().gameMode; }
    public Connection getConnection() { return Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getConnection(); }
    public static class LoggingIn extends ClientPlayerNetworkEvent {}
    public static class LoggingOut extends ClientPlayerNetworkEvent {}
    /** Not fired by Keystone yet. */
    public static class Clone extends ClientPlayerNetworkEvent {}
}
