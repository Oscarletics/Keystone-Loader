package dev.keystone.compat.neoforge;

import java.util.HashMap;
import java.util.List;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.bus.api.IEventBus;

/** NeoForge's AddServerReloadListenersEvent on 26.x: mods' server data listeners, added after vanilla's, with their registry context. */
public final class ServerReloads {
    private ServerReloads() {}
    public static void add(IEventBus bus, List<PreparableReloadListener> out) {
        ReloadableServerResources r = ReloadContext.current();
        if (r == null) return;
        net.neoforged.neoforge.event.AddServerReloadListenersEvent e = new net.neoforged.neoforge.event.AddServerReloadListenersEvent(r, new HashMap<>());
        bus.post(e);
        List<PreparableReloadListener> mods = e.keystone$sorted();
        out.addAll(mods);
        ReloadContext.injectAll(out, r);
    }
}
