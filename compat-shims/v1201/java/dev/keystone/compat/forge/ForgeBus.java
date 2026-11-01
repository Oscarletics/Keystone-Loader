package dev.keystone.compat.forge;

import java.util.function.Consumer;
import net.minecraftforge.eventbus.api.*;
/** IEventBus over EventCore. */
public final class ForgeBus implements IEventBus {
    private final EventCore core;
    public ForgeBus(String name) { core = new EventCore(name); }
    public void register(Object t) { core.register(t); }
    public void unregister(Object t) { core.unregister(t); }
    public boolean post(Event e) { return core.post(e).isCanceled(); }
    public <T extends Event> void addListener(EventPriority p, boolean rc, Class<T> type, Consumer<T> l) { core.add(p.ordinal(), rc, type, l, l); }
    public boolean has(Class<?> c) { return core.has(c); }
}
