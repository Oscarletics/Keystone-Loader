package dev.keystone.loader.transform;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.JarURLConnection;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.security.cert.Certificate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Child-first class loader for the game, its libraries, the adapter and mods. The JDK and
 * Keystone's own shared packages (API, manifest, loader, ASM) always come from the parent, so
 * mods and the loader see the same API classes.
 */
public final class KeystoneClassLoader extends URLClassLoader {
    static { ClassLoader.registerAsParallelCapable(); }

    private static final String[] PARENT_FIRST = {
            "java.", "javax.", "jdk.", "sun.", "com.sun.",
            "dev.keystone.api.", "dev.keystone.manifest.", "dev.keystone.loader.", "org.objectweb.asm.", "org.spongepowered."
    };
    private final List<ClassTransformer> transformers = new CopyOnWriteArrayList<ClassTransformer>();

    /**
     * @param urls game, library, adapter and mod jars
     * @param parent the launcher's loader
     */
    public KeystoneClassLoader(URL[] urls, ClassLoader parent) { super(urls, parent); }

    /** @param t transformer to add */
    public void addTransformer(ClassTransformer t) { transformers.add(t); }

    /** @param url jar to add at runtime */
    @Override public void addURL(URL url) { super.addURL(url); }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        for (String p : PARENT_FIRST) if (name.startsWith(p)) return super.loadClass(name, resolve);
        synchronized (getClassLoadingLock(name)) {
            Class<?> c = findLoadedClass(name);
            if (c == null) {
                try { c = findClass(name); }
                catch (ClassNotFoundException e) { c = getParent().loadClass(name); }
            }
            if (resolve) resolveClass(c);
            return c;
        }
    }

    /**
     * @param name binary class name
     * @return true if this loader already defined the class
     */
    public boolean isLoaded(String name) { synchronized (getClassLoadingLock(name)) { return findLoadedClass(name) != null; } }

    /**
     * Class bytes as this loader would define them.
     * @param name binary class name
     * @param transform apply transformers (all except the final one, i.e. Mixin, which asks for its input this way)
     * @return bytes, or null if there is no such class
     * @throws IOException on read failure
     */
    public byte[] getClassBytes(String name, boolean transform) throws IOException {
        String internal = name.replace('.', '/');
        URL res = findResource(internal + ".class");
        if (res == null) return null;
        byte[] bytes;
        try (InputStream in = res.openStream()) { bytes = readAll(in); }
        if (transform) for (ClassTransformer t : transformers) if (!t.isFinal() && t.handles(internal)) bytes = t.transform(internal, bytes);
        return bytes;
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        String internal = name.replace('.', '/');
        URL res = findResource(internal + ".class");
        if (res == null) throw new ClassNotFoundException(name);
        byte[] bytes;
        CodeSource cs;
        try {
            URLConnection conn = res.openConnection();
            URL src = conn instanceof JarURLConnection ? ((JarURLConnection) conn).getJarFileURL() : res;
            cs = new CodeSource(src, (Certificate[]) null);
            try (InputStream in = conn.getInputStream()) { bytes = readAll(in); }
        } catch (IOException e) {
            throw new ClassNotFoundException(name, e);
        }
        for (ClassTransformer t : transformers) if (!t.isFinal() && t.handles(internal)) bytes = t.transform(internal, bytes);
        for (ClassTransformer t : transformers) if (t.isFinal() && t.handles(internal)) bytes = t.transform(internal, bytes);
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            String pkg = name.substring(0, dot);
            if (getPackage(pkg) == null) {
                try { definePackage(pkg, null, null, null, null, null, null, null); } catch (IllegalArgumentException ignored) { }
            }
        }
        return defineClass(name, bytes, 0, bytes.length, new ProtectionDomain(cs, null, this, null));
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        return b.toByteArray();
    }
}
