package dev.keystone.loader.python;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.config.KeystoneConfig;
import dev.keystone.manifest.ModManifest;

import java.io.*;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

/**
 * Starts the Python runtime the first time a mod needs it.
 *
 * <p>GraalPy is about 200 MB, so it is not bundled. The keystone-python jar lists the exact Maven
 * Central jars and their SHA-256 in {@code META-INF/keystone/graalpy.lock}; they are downloaded once
 * to {@code ~/.keystone/cache/graalpy-<version>/} (or {@code -Dkeystone.cacheDir}) and every file is
 * checked against its hash. {@code -Dkeystone.graalpyDir=<dir>} uses a folder prepared by hand
 * (offline installs); the hashes are still checked.</p>
 *
 * <p>{@code python.enabled} in {@code config/keystone.toml} is on by default. When it is off, a mod
 * that declares any {@code py:} entrypoint is not discovered and not loaded: it is not on the game
 * class path, it adds no data pack or resource pack, it is not in the mods list, and other mods see
 * it as not loaded. The log names each such mod and says it was skipped because Python support is
 * disabled. That skip is not a loading failure. A mod with only Java entrypoints still loads.
 * Changing the setting applies on the next launch.</p>
 */
public final class PythonSupport {
    private PythonSupport() {}
    /** Manifest attribute that marks the bridge jar. */
    public static final String BRIDGE_ATTRIBUTE = "Keystone-Python-Bridge";
    /** Config key in {@code config/keystone.toml}. Default {@code true}. */
    public static final String KEY = KeystoneConfig.PYTHON;
    private static File bridgeJar;
    private static PythonHost host;
    private static long startupMillis = -1;

    /** @param jar the keystone-python jar found on the launch class path (hidden from the game) */
    public static void setBridgeJar(File jar) { bridgeJar = jar; }
    /** @param entry an entrypoint value @return whether it names a Python function */
    public static boolean isPython(String entry) { return entry != null && entry.startsWith("py:"); }

    /**
     * @return true when Python mods should load. Missing config, a missing key, or an unreadable
     * file all count as on (the default). An explicit {@code python.enabled = false} is off.
     */
    public static boolean enabled() { return KeystoneConfig.flag(KEY, true); }

    /** @return label for the settings toggle */
    public static String toggleLabel() { return "Python support: " + (enabled() ? "On" : "Off"); }

    /**
     * Saves the toggle. Takes effect on the next launch.
     * @param on new value
     * @return outcome for the settings screen
     */
    public static synchronized Result setEnabled(boolean on) {
        if (!KeystoneConfig.readable())
            return new Result(false, "Could not open " + KeystoneConfig.configFile(java.nio.file.Paths.get("")));
        try {
            KeystoneConfig.setFlag(KEY, on);
        } catch (Throwable t) {
            return new Result(false, "Could not save the setting: " + t);
        }
        return new Result(true, on
                ? "Python support: on. Restart the game to load Python mods."
                : "Python support: off. Restart the game. Python mods will be skipped and the Python runtime will not be downloaded or started.");
    }

    /** @return toggles the setting */
    public static Result toggle() { return setEnabled(!enabled()); }

    /**
     * The load-time decision: a {@code py:} entrypoint is skipped only when Python support is off.
     * Java entrypoints are never skipped here. A skip is not a failure. Discovery already leaves
     * Python mods out entirely; this only guards a {@code py:} entrypoint that still reached init.
     * @param entry entrypoint value, or null
     * @return true when the loader must not initialise this entrypoint
     */
    public static boolean skipEntrypoint(String entry) { return isPython(entry) && !enabled(); }

    /**
     * A mod is a Python mod when any entrypoint (main, client, or another kind) is {@code py:}.
     * One {@code py:} entrypoint unloads the whole jar: its data pack and assets ship in that jar,
     * so leaving the jar loaded would keep recipes and models for content the Python code never registers.
     * @param manifest parsed manifest, or null
     * @return true when the mod declares a Python entrypoint
     */
    public static boolean isPythonMod(ModManifest manifest) {
        if (manifest == null) return false;
        for (String entry : manifest.entrypoints().values()) if (isPython(entry)) return true;
        return false;
    }

    /**
     * Discovery rule when Python support is off: do not load a mod that declares any {@code py:}
     * entrypoint, including a mod that also has Java entrypoints. A pure Java mod is kept.
     * When Python support is on, or the config has not been loaded yet, nothing is unloaded
     * (the default is on, and discovery must not create the config file).
     * @param manifest parsed manifest, or null
     * @return true when discovery must drop this mod
     */
    public static boolean unloadMod(ModManifest manifest) {
        return isPythonMod(manifest) && !KeystoneConfig.flagIfLoaded(KEY, true);
    }

    /**
     * @param name mod name
     * @param id mod id
     * @param version mod version
     * @return the info log line for a Python mod left out of discovery
     */
    public static String skipMessage(String name, String id, String version) {
        return "Skipped " + name + " (" + id + " " + version + ") because Python support is disabled. "
                + "The mod was not loaded: it is not on the class path, adds no data pack or resource pack, and is not in the mods list. "
                + "The Python runtime was not downloaded or started. This skip is not a loading failure; Java mods still load.";
    }

    /**
     * @param name mod name
     * @param id mod id
     * @param version mod version
     * @param entry the skipped {@code py:} entrypoint
     * @return the info log line for a {@code py:} entrypoint that still reached init
     */
    public static String skipMessage(String name, String id, String version, String entry) {
        return "Skipped " + name + " (" + id + " " + version + ") because Python support is disabled. Not running " + entry
                + ". The Python runtime was not downloaded or started. This skip is not a loading failure; Java mods still load.";
    }

    /** Outcome of {@link #setEnabled(boolean)}. */
    public static final class Result {
        /** True when the setting was saved. */ public final boolean ok;
        /** Player-facing message. */ public final String message;
        Result(boolean ok, String message) { this.ok = ok; this.message = message; }
    }

    /** @return milliseconds spent starting Python (download excluded), or -1 if it never started */
    public static long startupMillis() { return startupMillis; }

    /**
     * @param gameLoader parent for the runtime's class loader
     * @return the started host
     * @throws Exception if the runtime cannot be fetched or started
     */
    public static synchronized PythonHost host(ClassLoader gameLoader) throws Exception {
        if (!enabled()) throw new IllegalStateException("Python support is disabled; not starting the Python runtime");
        if (host != null) return host;
        String spec = System.getProperty("java.specification.version");
        if (spec.startsWith("1.") || Integer.parseInt(spec) < 17)
            throw new IllegalStateException("Python mods need Java 17 or newer (Minecraft 1.18+); this game runs Java " + spec);
        if (bridgeJar == null) throw new IllegalStateException("keystone-python is not installed (re-run the Keystone installer)");
        List<URL> urls = new ArrayList<URL>();
        urls.add(bridgeJar.toURI().toURL());
        for (File f : runtimeJars()) urls.add(f.toURI().toURL());
        long t0 = System.nanoTime();
        ClassLoader cl = new ChildFirst(urls.toArray(new URL[0]), gameLoader);
        Thread th = Thread.currentThread();
        ClassLoader old = th.getContextClassLoader();
        th.setContextClassLoader(cl);
        try {
            host = (PythonHost) Class.forName("dev.keystone.python.GraalPyHost", true, cl).getDeclaredConstructor().newInstance();
        } finally { th.setContextClassLoader(old); }
        startupMillis = (System.nanoTime() - t0) / 1000000;
        KeystoneLoader.log("Python ready: " + host.describe() + " in " + startupMillis + " ms");
        return host;
    }

    /**
     * Looks in the bridge and GraalPy jars before the game: the bridge jar is also on the launch
     * class path, where its classes could not see GraalPy.
     */
    static final class ChildFirst extends URLClassLoader {
        static { registerAsParallelCapable(); }
        ChildFirst(URL[] urls, ClassLoader parent) { super(urls, parent); }
        @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                Class<?> c = findLoadedClass(name);
                if (c == null && !name.startsWith("java.") && !name.startsWith("dev.keystone.api.") && !name.startsWith("dev.keystone.loader.")) {
                    try { c = findClass(name); } catch (ClassNotFoundException e) { /* parent */ }
                }
                if (c == null) c = super.loadClass(name, false);
                if (resolve) resolveClass(c);
                return c;
            }
        }
        @Override public URL getResource(String name) { URL u = findResource(name); return u != null ? u : super.getResource(name); }
    }

    /** One locked runtime jar. */
    static final class Lib {
        final String coords, sha256; final long size;
        Lib(String coords, String sha256, long size) { this.coords = coords; this.sha256 = sha256; this.size = size; }
        String fileName() { String[] p = coords.split(":"); return p[1] + "-" + p[2] + ".jar"; }
        String url() { String[] p = coords.split(":"); return "https://repo1.maven.org/maven2/" + p[0].replace('.', '/') + "/" + p[1] + "/" + p[2] + "/" + fileName(); }
    }

    static List<Lib> lock() throws IOException {
        List<Lib> out = new ArrayList<Lib>();
        try (JarFile j = new JarFile(bridgeJar)) {
            ZipEntry e = j.getEntry("META-INF/keystone/graalpy.lock");
            if (e == null) throw new IOException("graalpy.lock missing from " + bridgeJar.getName());
            BufferedReader r = new BufferedReader(new InputStreamReader(j.getInputStream(e), "UTF-8"));
            for (String line; (line = r.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split("\\s+");
                out.add(new Lib(p[0], p[1], Long.parseLong(p[2])));
            }
        }
        return out;
    }

    static List<File> runtimeJars() throws IOException {
        List<Lib> libs = lock();
        String version = libs.get(0).coords.split(":")[2];
        for (Lib l : libs) if (l.coords.startsWith("org.graalvm.polyglot:polyglot:")) version = l.coords.split(":")[2];
        String override = System.getProperty("keystone.graalpyDir");
        File dir = override != null ? new File(override)
                : new File(System.getProperty("keystone.cacheDir", new File(System.getProperty("user.home"), ".keystone/cache").getPath()), "graalpy-" + version);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
        long missing = 0;
        for (Lib l : libs) if (!new File(dir, l.fileName()).isFile()) missing += l.size;
        if (missing > 0) KeystoneLoader.log("A mod uses Python: downloading the GraalPy " + version + " runtime (" + (missing >> 20) + " MB, once) to " + dir);
        List<File> out = new ArrayList<File>();
        for (Lib l : libs) {
            File f = new File(dir, l.fileName());
            File ok = new File(dir, l.fileName() + ".verified");
            String stamp = l.sha256 + " " + f.length() + " " + f.lastModified();
            if (f.isFile() && ok.isFile() && stamp.equals(read(ok))) { out.add(f); continue; }
            if (!f.isFile() || f.length() != l.size || !l.sha256.equals(sha256(f))) {
                if (override != null) throw new IOException(f + " is missing or does not match graalpy.lock (expected SHA-256 " + l.sha256 + ")");
                download(l, f);
            }
            stamp = l.sha256 + " " + f.length() + " " + f.lastModified();
            write(ok, stamp);
            out.add(f);
        }
        return out;
    }

    private static void download(Lib l, File dest) throws IOException {
        File tmp = new File(dest.getPath() + "." + java.util.UUID.randomUUID() + ".part"); // unique: instances may share the cache
        IOException last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                java.net.URLConnection c = new URL(l.url()).openConnection();
                c.setConnectTimeout(15000); c.setReadTimeout(60000);
                try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(tmp)) {
                    byte[] b = new byte[1 << 16];
                    for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
                }
                String got = sha256(tmp);
                if (!got.equals(l.sha256)) throw new IOException("SHA-256 mismatch for " + l.url() + ": got " + got + ", expected " + l.sha256);
                if (dest.exists() && !dest.delete()) throw new IOException("cannot replace " + dest);
                if (!tmp.renameTo(dest)) throw new IOException("cannot move " + tmp + " to " + dest);
                KeystoneLoader.log("  " + l.fileName() + " (" + (l.size >> 10) + " KB) verified");
                return;
            } catch (IOException e) { last = e; tmp.delete(); }
        }
        throw new IOException("could not download " + l.url() + " (" + last.getMessage() + ")", last);
    }

    static String sha256(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] b = new byte[1 << 16];
            for (int n; (n = in.read(b)) > 0; ) md.update(b, 0, n);
            StringBuilder s = new StringBuilder();
            for (byte x : md.digest()) s.append(String.format("%02x", x));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }
    private static String read(File f) throws IOException { return new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8").trim(); }
    private static void write(File f, String s) throws IOException { java.nio.file.Files.write(f.toPath(), s.getBytes("UTF-8")); }
}
