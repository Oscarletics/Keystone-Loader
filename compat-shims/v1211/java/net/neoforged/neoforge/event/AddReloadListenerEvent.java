package net.neoforged.neoforge.event;

import java.util.*;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.bus.api.Event;
public class AddReloadListenerEvent extends Event {
    private final List<PreparableReloadListener> listeners = new ArrayList<>();
    public void addListener(PreparableReloadListener l) { listeners.add(l); }
    public List<PreparableReloadListener> getListeners() { return listeners; }
}
