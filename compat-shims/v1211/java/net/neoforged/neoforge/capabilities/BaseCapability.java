package net.neoforged.neoforge.capabilities;

import net.minecraft.resources.ResourceLocation;
public abstract class BaseCapability<T, C> {
    private final ResourceLocation name; private final Class<T> type; private final Class<C> context;
    protected BaseCapability(ResourceLocation n, Class<T> t, Class<C> c) { name = n; type = t; context = c; }
    public final ResourceLocation name() { return name; }
    public final Class<T> typeClass() { return type; }
    public final Class<C> contextClass() { return context; }
}
