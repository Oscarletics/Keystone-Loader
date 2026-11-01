package dev.keystone.loader.mixin;

import org.spongepowered.asm.service.IGlobalPropertyService;
import org.spongepowered.asm.service.IPropertyKey;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Mixin global properties backed by a map. */
public final class KeystoneGlobalProperties implements IGlobalPropertyService {
    private static final Map<String, Object> PROPS = new ConcurrentHashMap<String, Object>();
    private static final class Key implements IPropertyKey {
        final String name; Key(String n) { name = n; }
        @Override public String toString() { return name; }
    }
    /** Creates the service (Mixin instantiates it). */
    public KeystoneGlobalProperties() {}
    @Override public IPropertyKey resolveKey(String name) { return new Key(name); }
    @SuppressWarnings("unchecked") @Override public <T> T getProperty(IPropertyKey key) { return (T) PROPS.get(key.toString()); }
    @Override public void setProperty(IPropertyKey key, Object value) { if (value == null) PROPS.remove(key.toString()); else PROPS.put(key.toString(), value); }
    @SuppressWarnings("unchecked") @Override public <T> T getProperty(IPropertyKey key, T def) { Object v = PROPS.get(key.toString()); return v == null ? def : (T) v; }
    @Override public String getPropertyString(IPropertyKey key, String def) { Object v = PROPS.get(key.toString()); return v == null ? def : v.toString(); }
}
