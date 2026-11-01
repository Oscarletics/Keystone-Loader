package net.neoforged.neoforge.client.event;

import net.minecraft.client.KeyMapping;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
public class RegisterKeyMappingsEvent extends Event implements IModBusEvent {
    public void register(KeyMapping k) { dev.keystone.compat.GameHooks.addKeyMapping(k); }
}
