package dev.keystone.loader.launch;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.discovery.ModDiscovery;
import dev.keystone.loader.transform.ClassTransformer;
import dev.keystone.loader.transform.KeystoneClassLoader;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.*;

/**
 * Bootstrap ("Keystone Launch"). The launcher profile runs this class instead of the game's
 * main class. It builds a {@link KeystoneClassLoader} over the game, its libraries and the
 * version adapter, discovers mods, then starts the game inside that loader.
 *
 * <p>System properties:
 * <ul>
 *   <li>{@code keystone.gameClasspath}: game jar, libraries and adapter (path-separator list)</li>
 *   <li>{@code keystone.mainClass}: the game's main class</li>
 *   <li>{@code keystone.gameVersion}: e.g. {@code 26.3}</li>
 *   <li>{@code keystone.modsDir}: mods folder (default {@code mods})</li>
 * </ul>
 * Program arguments are passed to the game unchanged.
 */
public final class KeystoneLauncher {
    private KeystoneLauncher() {}

    /**
     * @param args game arguments
     * @throws Throwable anything the game throws
     */
    public static void main(String[] args) throws Throwable {
        // Launchers such as Prism put the game on the JVM classpath and run us as the main class:
        // reuse that classpath (Keystone/ASM packages stay parent-first) and default to the client main.
        String cp = System.getProperty("keystone.gameClasspath", System.getProperty("java.class.path"));
        String mainClass = System.getProperty("keystone.mainClass", "net.minecraft.client.main.Main");
        String gameVersion = required("keystone.gameVersion");
        File modsDir = new File(System.getProperty("keystone.modsDir", "mods"));

        List<URL> urls = new ArrayList<URL>();
        for (String p : cp.split(File.pathSeparator)) if (!p.isEmpty()) urls.add(new File(p).toURI().toURL());

        ModDiscovery.Result mods = ModDiscovery.scan(modsDir, gameVersion, KeystoneLoader.API_VERSION, KeystoneLoader.DEFAULT_MODULES);
        for (File jar : mods.jars()) urls.add(jar.toURI().toURL());

        KeystoneClassLoader loader = new KeystoneClassLoader(urls.toArray(new URL[0]), KeystoneLauncher.class.getClassLoader());
        List<String> transformers = new ArrayList<String>();
        for (ClassTransformer t : ServiceLoader.load(ClassTransformer.class, loader)) {
            loader.addTransformer(t);
            transformers.add(t.getClass().getSimpleName());
        }
        KeystoneLoader.setup(loader, gameVersion, mods);
        KeystoneLoader.log("Keystone " + KeystoneLoader.VERSION + " starting Minecraft " + gameVersion + " (Java " + System.getProperty("java.version") + ")");
        mods.printReport();
        boolean client = mainClass.contains(".client.");
        if (!mods.fatal().isEmpty()) {
            for (String e : mods.fatal()) KeystoneLoader.addDiscoveryProblem(e);
            KeystoneLoader.writeReport();
            if (!client) {
                KeystoneLoader.logError("Refusing to start the server: fix the mod errors above.");
                System.exit(1);
            }
            KeystoneLoader.log("Starting without the broken mods; the game will show what went wrong.");
        }
        Thread.currentThread().setContextClassLoader(loader);
        if (!transformers.isEmpty()) KeystoneLoader.log("Transformers: " + transformers);
        dev.keystone.loader.mixin.MixinSupport.init(loader, gameVersion, client, mods.mods());
        Method main = Class.forName(mainClass, true, loader).getMethod("main", String[].class);
        main.invoke(null, (Object) args);
    }

    private static String required(String key) {
        String v = System.getProperty(key);
        if (v == null || v.isEmpty()) throw new IllegalStateException("Missing -D" + key);
        return v;
    }
}
