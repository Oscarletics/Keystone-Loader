package net.fabricmc.fabric.api.event;

import net.minecraft.resources.ResourceLocation;

/** A Fabric event: listeners are registered, {@link #invoker()} calls them all. */
public abstract class Event<T> {
    /** The default phase. */
    public static final ResourceLocation DEFAULT_PHASE = ResourceLocation.tryParse("fabric:default");
    protected volatile T invoker;
    public final T invoker() { return invoker; }
    public abstract void register(T listener);
    public void register(ResourceLocation phase, T listener) { register(listener); }
    public void addPhaseOrdering(ResourceLocation firstPhase, ResourceLocation secondPhase) {}
}
