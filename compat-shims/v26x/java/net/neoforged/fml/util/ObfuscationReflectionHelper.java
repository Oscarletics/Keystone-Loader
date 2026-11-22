package net.neoforged.fml.util;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Keystone runs NeoForge mods on official (unobfuscated) names, so these lookups use the given name as-is.
 * Still present because some 26.x mods call this FML helper even though 26.3 NeoForge no longer ships it.
 */
public class ObfuscationReflectionHelper {
    private ObfuscationReflectionHelper() {}

    public static String remapName(Object domain, String name) { return name; }

    public static Field findField(Class<?> c, String name) {
        try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f; }
        catch (NoSuchFieldException e) { throw new UnableToFindFieldException(e); }
    }

    public static Method findMethod(Class<?> c, String name, Class<?>... params) {
        try { Method m = c.getDeclaredMethod(name, params); m.setAccessible(true); return m; }
        catch (NoSuchMethodException e) { throw new UnableToFindMethodException(e); }
    }

    public static <T> Constructor<T> findConstructor(Class<T> c, Class<?>... params) {
        try { Constructor<T> k = c.getDeclaredConstructor(params); k.setAccessible(true); return k; }
        catch (NoSuchMethodException e) { throw new UnableToFindMethodException(e); }
    }

    @SuppressWarnings("unchecked")
    public static <T, E> T getPrivateValue(Class<? super E> c, E inst, String name) {
        try { return (T) findField(c, name).get(inst); }
        catch (IllegalAccessException e) { throw new RuntimeException(e); }
    }

    public static <T, E> void setPrivateValue(Class<? super T> c, T inst, E value, String name) {
        try { findField(c, name).set(inst, value); }
        catch (IllegalAccessException e) { throw new RuntimeException(e); }
    }

    public static class UnableToFindFieldException extends RuntimeException {
        public UnableToFindFieldException(Exception e) { super(e); }
    }
    public static class UnableToFindMethodException extends RuntimeException {
        public UnableToFindMethodException(Exception e) { super(e); }
    }
}
