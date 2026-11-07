package net.neoforged.neoforge.client.event;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Mod-bus event for adding client resource reload listeners. */
public class RegisterClientReloadListenersEvent extends Event implements IModBusEvent {
    private final ReloadableResourceManager rm;
    public RegisterClientReloadListenersEvent(ReloadableResourceManager rm) { this.rm = rm; }
    public void registerReloadListener(PreparableReloadListener l) { rm.registerReloadListener(l); }
}
