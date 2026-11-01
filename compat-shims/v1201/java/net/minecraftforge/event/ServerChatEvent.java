package net.minecraftforge.event;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.*;
@Cancelable
public class ServerChatEvent extends Event {
    private final ServerPlayer player; private final String raw; private Component message;
    public ServerChatEvent(ServerPlayer p, String raw, Component msg) { player = p; this.raw = raw; message = msg; }
    public ServerPlayer getPlayer() { return player; }
    public String getUsername() { return player.getGameProfile().getName(); }
    public String getRawText() { return raw; }
    public Component getMessage() { return message; }
    public void setMessage(Component c) { message = c; }
}
