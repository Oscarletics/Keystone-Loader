package net.neoforged.neoforge.client.event;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.neoforged.bus.api.Event;
public abstract class ClientPlayerNetworkEvent extends Event {
    public MultiPlayerGameMode getMultiPlayerGameMode() { return Minecraft.getInstance().gameMode; }
    public LocalPlayer getPlayer() { return Minecraft.getInstance().player; }
    public Connection getConnection() { return Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getConnection(); }
    public static class LoggingIn extends ClientPlayerNetworkEvent {}
    public static class LoggingOut extends ClientPlayerNetworkEvent {}
    /** Not fired by Keystone yet. */
    public static class Clone extends ClientPlayerNetworkEvent {}
}
