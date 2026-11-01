package net.neoforged.fml.event.lifecycle;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.IModBusEvent;
public abstract class ModLifecycleEvent extends Event implements IModBusEvent {
    private final ModContainer container;
    protected ModLifecycleEvent(ModContainer c) { container = c; }
    public ModContainer getContainer() { return container; }
    public String description() { return getClass().getSimpleName(); }
}
