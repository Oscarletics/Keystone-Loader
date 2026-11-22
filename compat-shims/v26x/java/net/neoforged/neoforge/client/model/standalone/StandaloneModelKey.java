package net.neoforged.neoforge.client.model.standalone;

import net.minecraft.client.resources.model.ModelDebugName;

/** Identity-keyed handle for a NeoForge standalone (non-block/item) model. */
public final class StandaloneModelKey<T> {
    private final ModelDebugName name;

    public StandaloneModelKey(ModelDebugName name) { this.name = name; }

    public String getName() { return name.debugName(); }

    @Override public String toString() { return "StandaloneModelKey[" + name.debugName() + "]"; }
}
