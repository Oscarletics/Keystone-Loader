package dev.keystone.adapter.v26;

import org.junit.jupiter.api.Test;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 26.4 vanilla commands already pass {@code SerializableArgument.BrigadierWrapper}
 * (the contextful and context-free records). {@code ArgumentTypes26.wrap} must leave those
 * alone. Replacing them makes {@code /setblock} and {@code /give} reject the argument.
 */
class ArgumentTypes26Test {
    @Test void leavesVanillaBrigadierWrappersAlone() throws Exception {
        Path root = Path.of(System.getProperty("user.dir"));
        if (!Files.isRegularFile(root.resolve(".cache/minecraft/26.4/game.jar"))) root = root.getParent();
        Path game = root.resolve(".cache/minecraft/26.4/game.jar");
        Path brigadier = root.resolve(".cache/minecraft/26.4/libraries/com/mojang/brigadier/1.3.11/brigadier-1.3.11.jar");
        Path adapter = root.resolve("keystone-adapter-26x/build/classes/java/main");
        if (!Files.isDirectory(adapter)) adapter = root.resolve("build/classes/java/main");
        assertTrue(Files.isRegularFile(game), "26.4 game.jar missing");
        assertTrue(Files.isRegularFile(brigadier), "26.4 brigadier missing");
        assertTrue(Files.isDirectory(adapter), "adapter classes missing at " + adapter);

        try (URLClassLoader loader = new ChildFirst(new URL[] {
                game.toUri().toURL(), brigadier.toUri().toURL(), adapter.toUri().toURL() },
                ArgumentTypes26Test.class.getClassLoader())) {
            Class<?> serial = loader.loadClass("net.minecraft.commands.arguments.SerializableArgument");
            Class<?> contextFree = loader.loadClass("net.minecraft.commands.arguments.SerializableArgument$ContextFree");
            Class<?> wrapperClass = loader.loadClass(
                    "net.minecraft.commands.arguments.SerializableArgument$ContextFreeBrigadierWrapper");
            Object raw = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[] { contextFree },
                    (proxy, method, args) -> {
                        if (method.isDefault()) return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
                        if (method.getDeclaringClass() == Object.class) return switch (method.getName()) {
                            case "toString" -> "raw-argument";
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "equals" -> proxy == (args == null ? null : args[0]);
                            default -> null;
                        };
                        return null;
                    });
            Object vanilla = wrapperClass.getConstructor(contextFree).newInstance(raw);
            assertTrue(vanilla.getClass().getName().endsWith("BrigadierWrapper"), vanilla.getClass().getName());

            Class<?> api = loader.loadClass("dev.keystone.compat.ArgumentTypes26");
            Class<?> argumentType = loader.loadClass("com.mojang.brigadier.arguments.ArgumentType");
            Object wrapped = api.getMethod("wrap", argumentType).invoke(null, vanilla);
            assertSame(vanilla, wrapped, "vanilla wrapper was replaced");
            assertTrue(serial.isInstance(raw));
        }
    }

    /** Parent-first would bind ArgumentTypes26 to a loader that cannot see the 26.4 game jar. */
    private static final class ChildFirst extends URLClassLoader {
        ChildFirst(URL[] urls, ClassLoader parent) { super(urls, parent); }

        @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (name.startsWith("dev.keystone.compat.ArgumentTypes26")
                    || name.startsWith("net.minecraft.")
                    || name.startsWith("com.mojang.brigadier.")) {
                synchronized (getClassLoadingLock(name)) {
                    Class<?> loaded = findLoadedClass(name);
                    if (loaded == null) {
                        try { loaded = findClass(name); }
                        catch (ClassNotFoundException ignored) { loaded = null; }
                    }
                    if (loaded != null) {
                        if (resolve) resolveClass(loaded);
                        return loaded;
                    }
                }
            }
            return super.loadClass(name, resolve);
        }
    }
}
