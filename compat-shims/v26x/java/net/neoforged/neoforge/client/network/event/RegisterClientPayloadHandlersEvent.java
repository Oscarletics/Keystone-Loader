package net.neoforged.neoforge.client.network.event;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.HandlerThread;

/** Client-only payload handlers (NeoForge 26.x). Codecs are registered on {@code RegisterPayloadHandlersEvent}. */
public class RegisterClientPayloadHandlersEvent extends Event implements IModBusEvent {
    public <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, IPayloadHandler<T> handler) {
        dev.keystone.compat.neoforge.NeoNet.clientHandler(type, handler);
    }
    public <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, HandlerThread thread, IPayloadHandler<T> handler) {
        register(type, handler);
    }
}
