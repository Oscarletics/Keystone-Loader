package dev.keystone.compat.neoforge;

import dev.keystone.compat.forge.EventCore;
import java.util.function.Consumer;
import net.neoforged.bus.api.*;
/** IEventBus over EventCore. */
public final class Bus implements IEventBus {
    final EventCore core;
    public Bus(String name) { core = new EventCore(name); }
    public void register(Object t) { core.register(t); }
    public int register(Object t, java.util.function.Predicate<Class<?>> accept) { return core.register(t, accept); }
    public void unregister(Object t) { core.unregister(t); }
    public <T extends Event> T post(T e) { return core.post(e); }
    public <T extends Event> void addListener(EventPriority p, boolean rc, Class<T> type, Consumer<T> l) { core.add(p.ordinal(), rc, type, l, l); }
    public boolean has(Class<?> c) { return core.has(c); }
}
