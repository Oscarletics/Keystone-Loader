package net.fabricmc.fabric.api.client.event.lifecycle.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.Minecraft;

/** Client start/stop. */
public final class ClientLifecycleEvents {
    private ClientLifecycleEvents() {}
    public static final Event<ClientStarted> CLIENT_STARTED = EventFactory.createArrayBacked(ClientStarted.class, cs -> m -> { for (ClientStarted c : cs) c.onClientStarted(m); });
    public static final Event<ClientStopping> CLIENT_STOPPING = EventFactory.createArrayBacked(ClientStopping.class, cs -> m -> { for (ClientStopping c : cs) c.onClientStopping(m); });
    @FunctionalInterface public interface ClientStarted { void onClientStarted(Minecraft client); }
    @FunctionalInterface public interface ClientStopping { void onClientStopping(Minecraft client); }
}
