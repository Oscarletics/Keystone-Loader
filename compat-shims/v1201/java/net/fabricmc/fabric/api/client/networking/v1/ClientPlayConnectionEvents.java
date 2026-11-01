package net.fabricmc.fabric.api.client.networking.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** Client connection events (INIT and JOIN; Keystone does not fire DISCONNECT yet). */
public final class ClientPlayConnectionEvents {
    private ClientPlayConnectionEvents() {}
    public static final Event<Init> INIT = EventFactory.createArrayBacked(Init.class, cs -> (h, m) -> { for (Init c : cs) c.onPlayInit(h, m); });
    public static final Event<Join> JOIN = EventFactory.createArrayBacked(Join.class, cs -> (h, s, m) -> { for (Join c : cs) c.onPlayReady(h, s, m); });
    public static final Event<Disconnect> DISCONNECT = EventFactory.createArrayBacked(Disconnect.class, cs -> (h, m) -> { for (Disconnect c : cs) c.onPlayDisconnect(h, m); });
    @FunctionalInterface public interface Init { void onPlayInit(ClientPacketListener handler, Minecraft client); }
    @FunctionalInterface public interface Join { void onPlayReady(ClientPacketListener handler, PacketSender sender, Minecraft client); }
    @FunctionalInterface public interface Disconnect { void onPlayDisconnect(ClientPacketListener handler, Minecraft client); }
}
