package net.minecraftforge.fml;

import java.util.*;
import java.util.function.Supplier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.config.*;
import net.minecraftforge.forgespi.language.IModInfo;
/** A loaded mod. */
public abstract class ModContainer {
    protected final String modId, namespace; protected final IModInfo modInfo;
    protected final Map<Class<?>, Supplier<?>> extensionPoints = new HashMap<>();
    protected ModContainer(IModInfo info) { modInfo = info; modId = info.getModId(); namespace = modId; }
    public final String getModId() { return modId; }
    public final String getNamespace() { return namespace; }
    public IModInfo getModInfo() { return modInfo; }
    public abstract IEventBus getEventBus();
    public void registerConfig(ModConfig.Type type, IConfigSpec spec) { dev.keystone.compat.forge.ForgeRuntime.addConfig(new ModConfig(type, spec, this)); }
    public void registerConfig(ModConfig.Type type, IConfigSpec spec, String fileName) { dev.keystone.compat.forge.ForgeRuntime.addConfig(new ModConfig(type, spec, this, fileName)); }
    public <T extends IExtensionPoint> void registerExtensionPoint(Class<? extends T> point, Supplier<? extends T> ext) { extensionPoints.put(point, ext); }
    public <T extends IExtensionPoint> void registerExtensionPoint(Class<? extends T> point, T ext) { extensionPoints.put(point, () -> ext); }
    @SuppressWarnings("unchecked")
    public <T extends IExtensionPoint> Optional<T> getCustomExtension(Class<? extends T> point) { Supplier<?> s = extensionPoints.get(point); return s == null ? Optional.empty() : Optional.of((T) s.get()); }
    @Override public String toString() { return "ModContainer[" + modId + "]"; }
}
