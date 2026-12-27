package dev.keystone.loader.crash;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.compat.CompatSupport;
import dev.keystone.loader.compat.ConvertedMod;
import dev.keystone.loader.discovery.ModDiscovery;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Names the mod that owns a class on a stack trace, by the class file's jar (and, if the class is already
 * loaded, by its {@link java.security.CodeSource}).
 */
public final class ModAttribution {
    /** One loaded mod jar. */
    public static final class ModRef {
        /** The jar the classes were loaded from. */ public final File jar;
        /** Mod id. */ public final String id;
        /** Display name. */ public final String name;
        /** Version, possibly empty. */ public final String version;
        /** Canonical jar path, filled when the jar is indexed. */ String canon;
        /**
         * @param jar mod jar
         * @param id mod id
         * @param name display name
         * @param version version
         */
        public ModRef(File jar, String id, String name, String version) {
            this.jar = jar; this.id = id; this.name = name == null ? id : name; this.version = version == null ? "" : version;
        }
    }

    /** A stack frame that belongs to a mod. */
    public static final class Hit {
        /** Mod id. */ public final String modId;
        /** Display name. */ public final String modName;
        /** Version. */ public final String version;
        /** {@code class.method(file:line)}. */ public final String frame;
        Hit(ModRef m, String frame) { this.modId = m.id; this.modName = m.name; this.version = m.version; this.frame = frame; }
        /** @return one line for the log and the crash report */
        public String describe() {
            String ver = version == null || version.isEmpty() ? "" : " " + version;
            String who = modName == null || modName.isEmpty() || modName.equals(modId) ? modId : modName + " (" + modId + ver + ")";
            if (who.equals(modId) && !ver.isEmpty()) who = modId + ver;
            return frame == null || frame.isEmpty() ? who : who + " at " + frame;
        }
    }

    private static final Object LOCK = new Object();
    private static Map<String, ModRef> index = Collections.emptyMap();
    private static String indexSig = "";

    private ModAttribution() {}

    /** For tests: forgets the class-to-mod index. */
    public static void resetForTests() { synchronized (LOCK) { index = Collections.emptyMap(); indexSig = ""; } }

    /**
     * @param error a crash
     * @return the mod frame closest to the root cause, or null if none of the loaded mods appear
     */
    public static Hit of(Throwable error) { return attribute(error, loadedMods()); }

    /**
     * @param error a crash, possibly with causes
     * @param mods jars to search
     * @return the mod frame closest to the root cause, or null
     */
    public static Hit attribute(Throwable error, List<ModRef> mods) {
        if (error == null || mods == null || mods.isEmpty()) return null;
        Map<String, ModRef> map = index(mods);
        Hit found = null;
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        for (Throwable c = error; c != null && seen.add(c); c = c.getCause()) {
            Hit h = first(c, map, mods);
            if (h != null) found = h;
        }
        return found;
    }

    /** @param className binary or {@code $$Lambda} name @return the mod that ships that class, or null */
    public static Hit ofClassName(String className) {
        List<ModRef> mods = loadedMods();
        if (className == null || mods.isEmpty()) return null;
        Map<String, ModRef> map = index(mods);
        ModRef m = matchName(className, map);
        if (m == null) m = matchLoaded(className, mods);
        return m == null ? null : new Hit(m, className);
    }

    static List<ModRef> loadedMods() {
        List<ModRef> r = new ArrayList<ModRef>();
        for (ModDiscovery.Candidate c : KeystoneLoader.mods())
            r.add(new ModRef(c.jar(), c.manifest().id(), c.manifest().name(), c.manifest().version()));
        for (ConvertedMod m : CompatSupport.loaded()) {
            if (m.jar == null || m.id == null) continue;
            r.add(new ModRef(m.jar, m.id, m.name == null || m.name.isEmpty() ? m.id : m.name, m.version == null ? "" : m.version));
        }
        return r;
    }

    private static Hit first(Throwable t, Map<String, ModRef> map, List<ModRef> mods) {
        StackTraceElement[] st = t.getStackTrace();
        if (st == null) return null;
        for (int i = 0; i < st.length; i++) {
            String cn = st[i].getClassName();
            ModRef m = matchName(cn, map);
            if (m == null) m = matchLoaded(cn, mods);
            if (m != null) return new Hit(m, frame(st[i]));
        }
        return null;
    }

    static ModRef matchName(String className, Map<String, ModRef> map) {
        if (className == null || className.isEmpty()) return null;
        ModRef m = map.get(className);
        if (m != null) return m;
        int lambda = className.indexOf("$$");
        if (lambda > 0) {
            m = map.get(className.substring(0, lambda));
            if (m != null) return m;
        }
        String s = className;
        int d;
        while ((d = s.lastIndexOf('$')) > 0) {
            s = s.substring(0, d);
            m = map.get(s);
            if (m != null) return m;
        }
        return null;
    }

    private static ModRef matchLoaded(String className, List<ModRef> mods) {
        if (framework(className)) return null;
        ClassLoader cl = KeystoneLoader.gameLoader();
        if (cl == null) return null;
        try {
            Class<?> c = Class.forName(className, false, cl);
            if (c.getProtectionDomain() == null || c.getProtectionDomain().getCodeSource() == null) return null;
            File loc = urlToFile(c.getProtectionDomain().getCodeSource().getLocation());
            if (loc == null) return null;
            String canon = loc.getCanonicalPath();
            for (ModRef m : mods) if (m.canon != null && m.canon.equals(canon)) return m;
        } catch (Throwable ignored) { }
        return null;
    }

    private static boolean framework(String n) {
        return n.startsWith("java.") || n.startsWith("jdk.") || n.startsWith("sun.") || n.startsWith("javax.")
                || n.startsWith("net.minecraft.") || n.startsWith("com.mojang.") || n.startsWith("org.lwjgl.")
                || n.startsWith("com.google.") || n.startsWith("it.unimi.") || n.startsWith("org.slf4j.")
                || n.startsWith("org.apache.") || n.startsWith("io.netty.") || n.startsWith("dev.keystone.")
                || n.startsWith("org.spongepowered.") || n.startsWith("com.llamalad7.");
    }

    private static String frame(StackTraceElement el) {
        StringBuilder b = new StringBuilder();
        b.append(el.getClassName()).append('.').append(el.getMethodName());
        if (el.getFileName() != null) {
            b.append('(').append(el.getFileName());
            if (el.getLineNumber() > 0) b.append(':').append(el.getLineNumber());
            b.append(')');
        }
        return b.toString();
    }

    private static Map<String, ModRef> index(List<ModRef> mods) {
        String sig = signature(mods);
        synchronized (LOCK) {
            if (sig.equals(indexSig)) return index;
            Map<String, ModRef> map = new HashMap<String, ModRef>();
            for (ModRef m : mods) {
                if (m.jar == null || !m.jar.isFile()) continue;
                try { m.canon = m.jar.getCanonicalPath(); } catch (IOException e) { m.canon = m.jar.getAbsolutePath(); }
                try (ZipFile z = new ZipFile(m.jar)) {
                    Enumeration<? extends ZipEntry> es = z.entries();
                    while (es.hasMoreElements()) {
                        String n = es.nextElement().getName();
                        if (!n.endsWith(".class") || n.startsWith("META-INF/")) continue;
                        map.putIfAbsent(n.substring(0, n.length() - 6).replace('/', '.'), m);
                    }
                } catch (IOException ignored) { }
            }
            index = map;
            indexSig = sig;
            return map;
        }
    }

    private static String signature(List<ModRef> mods) {
        StringBuilder b = new StringBuilder();
        for (ModRef m : mods) {
            b.append(m.id).append('\0');
            if (m.jar != null) b.append(m.jar.getAbsolutePath()).append('\0').append(m.jar.length()).append('\0').append(m.jar.lastModified());
            b.append('\n');
        }
        return b.toString();
    }

    static File urlToFile(URL u) {
        if (u == null) return null;
        try {
            String s = u.toString();
            int bang = s.indexOf("!/");
            if (s.startsWith("jar:") && bang > 0) u = new URL(s.substring(4, bang));
            return new File(u.toURI());
        } catch (Exception e) {
            return new File(u.getPath());
        }
    }
}
