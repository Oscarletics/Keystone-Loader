package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.event.IModBusEvent;
public abstract class ModLifecycleEvent extends Event implements IModBusEvent {
    private final ModContainer container;
    protected ModLifecycleEvent(ModContainer c) { container = c; }
    public ModContainer getContainer() { return container; }
    public String description() { return getClass().getSimpleName(); }
}
