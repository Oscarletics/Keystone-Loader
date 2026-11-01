package net.minecraftforge.fml.util;

import cpw.mods.modlauncher.api.INameMappingService;
import java.lang.reflect.*;
/** Keystone runs Forge mods on Mojang names; the converter already translated SRG names in string constants. */
public class ObfuscationReflectionHelper {
    public static String remapName(INameMappingService.Domain d, String name) { return name; }
    public static Field findField(Class<?> c, String name) { try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f; } catch (NoSuchFieldException e) { throw new UnableToFindFieldException(e); } }
    public static Method findMethod(Class<?> c, String name, Class<?>... params) { try { Method m = c.getDeclaredMethod(name, params); m.setAccessible(true); return m; } catch (NoSuchMethodException e) { throw new UnableToFindMethodException(e); } }
    public static <T> Constructor<T> findConstructor(Class<T> c, Class<?>... params) { try { Constructor<T> k = c.getDeclaredConstructor(params); k.setAccessible(true); return k; } catch (NoSuchMethodException e) { throw new UnableToFindMethodException(e); } }
    @SuppressWarnings("unchecked") public static <T, E> T getPrivateValue(Class<? super E> c, E inst, String name) { try { return (T) findField(c, name).get(inst); } catch (IllegalAccessException e) { throw new RuntimeException(e); } }
    public static <T, E> void setPrivateValue(Class<? super T> c, T inst, E value, String name) { try { findField(c, name).set(inst, value); } catch (IllegalAccessException e) { throw new RuntimeException(e); } }
    public static class UnableToFindFieldException extends RuntimeException { public UnableToFindFieldException(Exception e) { super(e); } }
    public static class UnableToFindMethodException extends RuntimeException { public UnableToFindMethodException(Exception e) { super(e); } }
}
