package dev.keystone.python;

import dev.keystone.api.ModContext;
import dev.keystone.loader.python.PythonHost;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.Value;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * One GraalPy context shared by all Python mods (like one JVM for Java mods). Mods are trusted
 * code, exactly like Java mods, so the context has full host access.
 */
public final class GraalPyHost implements PythonHost {
    private final Context context;
    private final Value runtime;
    private final Path cache;

    /** @throws IOException if the keystone package cannot be unpacked */
    public GraalPyHost() throws IOException {
        cache = Paths.get(System.getProperty("keystone.cacheDir", new File(System.getProperty("user.home"), ".keystone/cache").getPath()), "python");
        java.net.URL init = GraalPyHost.class.getResource("/keystone_py/keystone/__init__.py");
        if (init == null) throw new IOException("keystone Python package missing from keystone-python");
        Path lib;
        if ("file".equals(init.getProtocol())) lib = Paths.get(toUri(init)).getParent().getParent(); // development: build/resources
        else { File self = jarOf(GraalPyHost.class); lib = extract(self, "keystone_py/", cache.resolve("keystone-lib-" + sha1(self).substring(0, 12))); }
        HostAccess access = HostAccess.newBuilder(HostAccess.ALL)
                .targetTypeMapping(Double.class, Float.class, null, Double::floatValue)
                .build();
        context = Context.newBuilder("python")
                .allowAllAccess(true)
                .allowHostAccess(access)
                .hostClassLoader(GraalPyHost.class.getClassLoader())
                .option("engine.WarnInterpreterOnly", "false")
                .option("python.DontWriteBytecodeFlag", "true")
                .build();
        context.getBindings("python").putMember("_keystone_lib", lib.toString());
        context.eval("python", "import sys\nsys.path.insert(0, _keystone_lib)\nsys.dont_write_bytecode = True");
        runtime = context.eval("python", "import keystone._runtime\nkeystone._runtime");
    }

    @Override public String eval(String expression) {
        return context.eval("python", "str(" + expression + ")").asString();
    }

    @Override public String describe() {
        String v = "?";
        try (JarFile j = new JarFile(jarOf(GraalPyHost.class))) { v = j.getManifest().getMainAttributes().getValue("Keystone-GraalPy-Version"); }
        catch (IOException | RuntimeException e) { /* development build */ }
        return "GraalPy " + v + " Community, interpreter mode (Python " + context.eval("python", "import sys; sys.version.split()[0]").asString() + ")";
    }

    @Override public void run(String modId, File modJar, String entry, ModContext ctx) throws Exception {
        Path src = extract(modJar, "python/", cache.resolve("mods").resolve(modId + "-" + sha1(modJar).substring(0, 12)));
        Value err;
        try { err = runtime.invokeMember("run_entry", modId, src.toString(), entry, ctx); }
        catch (PolyglotException e) { throw new PythonError(modId, String.valueOf(e.getMessage()), String.valueOf(e.getMessage()) + "\n"); }
        if (!err.isNull()) throw new PythonError(modId, err.getArrayElement(0).asString(), err.getArrayElement(1).asString());
    }

    private static java.net.URI toUri(java.net.URL u) throws IOException {
        try { return u.toURI(); } catch (java.net.URISyntaxException e) { throw new IOException(e); }
    }

    private static File jarOf(Class<?> c) throws IOException {
        try { return new File(c.getProtectionDomain().getCodeSource().getLocation().toURI()); }
        catch (java.net.URISyntaxException e) { throw new IOException(e); }
    }

    /** Copies {@code prefix/**} from a jar (or classes folder in dev) to {@code dest} once per content hash. */
    static Path extract(File jar, String prefix, Path dest) throws IOException {
        Path done = dest.resolve(".complete");
        if (Files.isRegularFile(done)) return dest;
        Path tmp = dest.resolveSibling(dest.getFileName() + ".tmp" + System.nanoTime());
        try (JarFile j = new JarFile(jar)) {
            for (Enumeration<JarEntry> en = j.entries(); en.hasMoreElements(); ) {
                JarEntry e = en.nextElement();
                if (e.isDirectory() || !e.getName().startsWith(prefix)) continue;
                Path out = tmp.resolve(e.getName().substring(prefix.length())).normalize();
                if (!out.startsWith(tmp)) continue;
                Files.createDirectories(out.getParent());
                try (InputStream in = j.getInputStream(e)) { Files.copy(in, out); }
            }
        }
        Files.createDirectories(tmp);
        Files.write(tmp.resolve(".complete"), new byte[0]);
        try { Files.move(tmp, dest, StandardCopyOption.ATOMIC_MOVE); }
        catch (IOException e) { if (!Files.isRegularFile(done)) throw e; }
        return dest;
    }

    private static String sha1(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] b = new byte[1 << 16];
            for (int n; (n = in.read(b)) > 0; ) md.update(b, 0, n);
            StringBuilder s = new StringBuilder();
            for (byte x : md.digest()) s.append(String.format("%02x", x));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }
}
