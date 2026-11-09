package net.neoforged.neoforge.event;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.*;
public class ServerChatEvent extends Event implements ICancellableEvent {
    private final ServerPlayer player; private final String raw; private Component message;
    public ServerChatEvent(ServerPlayer p, String raw, Component msg) { player = p; this.raw = raw; message = msg; }
    public ServerPlayer getPlayer() { return player; }
    public String getUsername() { return player.getGameProfile().getName(); } // not26x
    //26x public String getUsername() { return player.getGameProfile().name(); }
    public String getRawText() { return raw; }
    public Component getMessage() { return message; }
    /** Keystone note: a changed message is not broadcast in place of the original yet. */
    public void setMessage(Component m) { message = m; }
}
