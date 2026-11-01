package net.minecraftforge.client.event;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
public class RegisterKeyMappingsEvent extends Event implements IModBusEvent {
    public void register(KeyMapping k) { dev.keystone.compat.GameHooks.addKeyMapping(k); }
}
