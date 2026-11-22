package net.neoforged.neoforge.client.event;

import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.event.SortedReloadListenerEvent;

public class AddClientReloadListenersEvent extends SortedReloadListenerEvent implements IModBusEvent {
    private final ReloadableResourceManager manager;
    public AddClientReloadListenersEvent(ReloadableResourceManager manager) { this.manager = manager; }
    public ReloadableResourceManager getResourceManager() { return manager; }
}
