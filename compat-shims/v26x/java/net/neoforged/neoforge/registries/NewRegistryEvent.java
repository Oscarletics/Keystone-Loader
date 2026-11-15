package net.neoforged.neoforge.registries;

import net.minecraft.core.Registry;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Fired before registration so mods can make their own registries. */
public class NewRegistryEvent extends Event implements IModBusEvent {
    public NewRegistryEvent() {}
    public <T> Registry<T> create(RegistryBuilder<T> b) { return b.create(); }
    /** The registry is already reachable through Keystone's registry lookup once created. */
    public <T> void register(Registry<T> r) { dev.keystone.compat.neoforge.ModRegistries.adopt(r); }
}
