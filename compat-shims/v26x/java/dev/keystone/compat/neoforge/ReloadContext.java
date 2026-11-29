package dev.keystone.compat.neoforge;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.ReloadableServerResources;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * NeoForge's context-aware reload listeners on 26.x: the registries and condition context a server data listener may
 * ask for while it applies data (getRegistryLookup() / getContext()), set for every listener before a reload runs.
 */
public final class ReloadContext {
    private ReloadContext() {}
    private record Ctx(ICondition.IContext context, HolderLookup.Provider registries) {}
    private static final Map<Object, Ctx> CONTEXTS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile ReloadableServerResources collecting;

    /** ReloadableServerResources.listeners() is running for these resources (the mod listeners are added on its return). */
    public static void collecting(ReloadableServerResources r) { collecting = r; }
    public static ReloadableServerResources current() { return collecting; }

    public static void inject(Object listener, ICondition.IContext context, HolderLookup.Provider registries) { CONTEXTS.put(listener, new Ctx(context, registries)); }
    public static ICondition.IContext context(Object listener) { Ctx c = CONTEXTS.get(listener); return c == null ? ICondition.IContext.EMPTY : c.context(); }
    public static HolderLookup.Provider registries(Object listener) {
        Ctx c = CONTEXTS.get(listener);
        if (c != null) return c.registries();
        ReloadableServerResources r = collecting;
        return r == null ? null : r.fullRegistries().lookup();
    }
    /** Gives every listener of this reload its context (vanilla's too: they ignore it). */
    public static void injectAll(Iterable<?> listeners, ReloadableServerResources r) {
        HolderLookup.Provider reg = r.fullRegistries().lookup();
        for (Object l : listeners) inject(l, ICondition.IContext.EMPTY, reg);
    }
}
