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
 *   <li>{@code keystone.safeMode}: if {@code true}, start with no mods loaded</li>
 *   <li>{@code keystone.gameDir}: game directory; {@code --gameDir} is copied here before mods are scanned</li>
 *   <li>a file named {@code keystone-safe-mode} in that game directory, or in the mods folder, loads no mods</li>
 * </ul>
 * Program arguments are passed to the game unchanged. {@code --gameDir} is the game directory used for the
 * safe-mode marker; when it is absent, the folder that contains the mods folder is used.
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
        String gameDirArg = gameDirArgument(args);
        if (gameDirArg != null) System.setProperty("keystone.gameDir", gameDirArg);

        List<URL> urls = new ArrayList<URL>();
        List<URL> hidden = new ArrayList<URL>();
        List<String> adapters = new ArrayList<String>();
        String adapter = null;
        File adapterFile = null;
        List<File> classpath = new ArrayList<File>();
        for (String p : cp.split(File.pathSeparator)) {
            if (p.isEmpty()) continue;
            File f = new File(p);
            // Version adapters declare the game versions they support; only the matching one is used.
            if (isPythonBridge(f)) { dev.keystone.loader.python.PythonSupport.setBridgeJar(f); hidden.add(f.toURI().toURL()); continue; }
            String supports = adapterVersions(f);
            if (supports != null) {
                adapters.add(f.getName() + " (" + supports + ")");
                if (!matches(supports, gameVersion) || adapter != null) { hidden.add(f.toURI().toURL()); continue; }
                adapter = f.getName(); adapterFile = f;
            }
            // 1.20.x/1.21.x ship obfuscated: run a copy remapped to Mojang's names instead.
            String side = dev.keystone.loader.remap.GameRemapper.obfuscatedSide(f);
            if (side != null) {
                hidden.add(f.toURI().toURL());
                f = dev.keystone.loader.remap.GameRemapper.remapped(f, gameVersion, side);
            }
            urls.add(f.toURI().toURL());
            classpath.add(f);
        }
        if (adapter == null) throw new IllegalStateException("No Keystone adapter supports Minecraft " + gameVersion + "; found: " + adapters);

        String side = mainClass.contains(".client.") ? "client" : "server";
        System.setProperty("keystone.side", side);
        // Before discovery, so python.enabled=false can leave Python mods out of the class path and the packs.
        // The game directory follows --gameDir (copied to keystone.gameDir above), like the safe-mode marker.
        java.nio.file.Path gameDir = ModDiscovery.gameDirectory(modsDir).toPath();
        dev.keystone.loader.config.KeystoneConfig.install(gameDir);
        // Fabric/Forge/NeoForge jars are converted (and cached) here; the converter only builds its indexes if one is found.
        final File adapterJar = adapterFile;
        final dev.keystone.loader.compat.ModConverter[] conv = new dev.keystone.loader.compat.ModConverter[1];
        ModDiscovery.Result mods = ModDiscovery.scan(modsDir, gameVersion, KeystoneLoader.API_VERSION, KeystoneLoader.DEFAULT_MODULES,
                Boolean.getBoolean("keystone.noCompat") ? null : jar -> {
                    if (conv[0] == null) conv[0] = dev.keystone.loader.compat.CompatSupport.converter(gameVersion, side, classpath, adapterJar);
                    return conv[0].convert(jar);
                });
        for (File jar : mods.jars()) urls.add(jar.toURI().toURL());

        KeystoneClassLoader loader = new KeystoneClassLoader(urls.toArray(new URL[0]), KeystoneLauncher.class.getClassLoader());
        for (URL h : hidden) loader.hide(h);
        // before anything logs: SLF4J < 2.0.9 (MC 1.20.1) finds its provider through the context class loader
        Thread.currentThread().setContextClassLoader(loader);
        List<String> transformers = new ArrayList<String>();
        for (ClassTransformer t : ServiceLoader.load(ClassTransformer.class, loader)) {
            loader.addTransformer(t);
            transformers.add(t.getClass().getSimpleName());
        }
        KeystoneLoader.setup(loader, gameVersion, mods);
        dev.keystone.loader.crash.LocalCrashReports.install(gameDir);
        dev.keystone.loader.compat.CompatSupport.setup(loader);
        KeystoneLoader.log("Keystone " + KeystoneLoader.VERSION + " starting Minecraft " + gameVersion + " (Java " + System.getProperty("java.version") + ") with adapter " + adapter);
        mods.printReport();
        boolean client = mainClass.contains(".client.");
        for (String s : mods.skipped()) KeystoneLoader.addDiscoveryProblem(s);
        if (!mods.fatal().isEmpty()) {
            for (String e : mods.fatal()) KeystoneLoader.addDiscoveryProblem(e);
            KeystoneLoader.writeReport();
            if (!client) {
                KeystoneLoader.logError("Refusing to start the server: fix the mod errors above.");
                System.exit(1);
            }
            KeystoneLoader.log("Starting without the broken mods; the game will show what went wrong.");
        } else if (!mods.skipped().isEmpty()) {
            KeystoneLoader.writeReport();
            KeystoneLoader.log("Skipped " + mods.skipped().size() + " broken mod(s); the other mods will still load.");
        }
        if (!transformers.isEmpty()) KeystoneLoader.log("Transformers: " + transformers);
        dev.keystone.loader.mixin.MixinSupport.init(loader, gameVersion, client, mods.mods());
        Method main = Class.forName(mainClass, true, loader).getMethod("main", String[].class);
        try {
            main.invoke(null, (Object) args);
        } catch (Throwable t) {
            // The game saves its own crash report for most crashes; this catches startup failures that escape it.
            dev.keystone.loader.crash.LocalCrashReports.onLaunchCrash(t);
            throw t;
        }
    }

    /**
     * @param args game arguments ({@code --gameDir path} or {@code --gameDir=path})
     * @return the game directory argument, or null
     */
    static String gameDirArgument(String[] args) {
        if (args == null) return null;
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            if (a == null) continue;
            if (a.startsWith("--gameDir=")) {
                String v = a.substring("--gameDir=".length());
                return v.isEmpty() ? null : v;
            }
            if ("--gameDir".equals(a) && i + 1 < args.length && args[i + 1] != null && !args[i + 1].startsWith("--"))
                return args[i + 1];
        }
        return null;
    }

    static boolean isPythonBridge(File f) {
        if (!f.isFile() || !f.getName().endsWith(".jar")) return false;
        try (java.util.jar.JarFile j = new java.util.jar.JarFile(f)) {
            java.util.jar.Manifest m = j.getManifest();
            return m != null && "true".equals(m.getMainAttributes().getValue(dev.keystone.loader.python.PythonSupport.BRIDGE_ATTRIBUTE));
        } catch (java.io.IOException e) { return false; }
    }

    /** @return the {@code Keystone-Adapter-For} manifest attribute of an adapter jar, else null */
    static String adapterVersions(File f) {
        if (!f.isFile() || !f.getName().endsWith(".jar")) return null;
        try (java.util.jar.JarFile j = new java.util.jar.JarFile(f)) {
            java.util.jar.Manifest m = j.getManifest();
            return m == null ? null : m.getMainAttributes().getValue("Keystone-Adapter-For");
        } catch (java.io.IOException e) { return null; }
    }

    /**
     * @param supports comma-separated versions; a trailing {@code *} matches a prefix (e.g. {@code 26.*})
     * @param version game version
     * @return true if supported
     */
    static boolean matches(String supports, String version) {
        for (String s : supports.split(",")) {
            s = s.trim();
            if (s.endsWith("*") ? version.startsWith(s.substring(0, s.length() - 1)) : version.equals(s)) return true;
        }
        return false;
    }

    private static String required(String key) {
        String v = System.getProperty(key);
        if (v == null || v.isEmpty()) throw new IllegalStateException("Missing -D" + key);
        return v;
    }
}
