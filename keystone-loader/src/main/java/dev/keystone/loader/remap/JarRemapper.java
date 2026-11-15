package dev.keystone.loader.remap;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.*;
import java.util.*;
import java.util.jar.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Rewrites an obfuscated Minecraft jar to Mojang's names, resolving inherited members through the class hierarchy. */
public final class JarRemapper extends Remapper {
    private final ProguardMappings m;
    private final Map<String, String[]> supers = new HashMap<String, String[]>(); // obf class -> [super, interfaces...]
    private final Map<String, String> memberCache = new HashMap<String, String>();

    private JarRemapper(ProguardMappings m) { this.m = m; }

    @Override public String map(String internalName) {
        String n = m.classes.get(internalName);
        return n != null ? n : internalName;
    }

    @Override public String mapMethodName(String owner, String name, String desc) {
        if (name.startsWith("<") || owner.startsWith("[")) return name;
        String r = find(owner, name + desc, true, new HashSet<String>());
        return r != null ? r : name;
    }

    @Override public String mapFieldName(String owner, String name, String desc) {
        String r = find(owner, name + ":" + desc, false, new HashSet<String>());
        return r != null ? r : name;
    }

    @Override public String mapRecordComponentName(String owner, String name, String desc) { return mapFieldName(owner, name, desc); }

    @Override public String mapInvokeDynamicMethodName(String name, String desc) {
        // Lambdas: the call site name is the functional interface's method; match it by name in that interface.
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() != Type.OBJECT) return name;
        String r = findByName(ret.getInternalName(), name, new HashSet<String>());
        return r != null ? r : name;
    }

    private String find(String owner, String key, boolean method, Set<String> seen) {
        if (!seen.add(owner)) return null;
        String ck = owner + '.' + key;
        if (memberCache.containsKey(ck)) return memberCache.get(ck);
        Map<String, String> own = (method ? m.methods : m.fields).get(owner);
        String r = own == null ? null : own.get(key);
        String[] s = supers.get(owner);
        if (r == null && s != null) for (String p : s) if (p != null && (r = find(p, key, method, seen)) != null) break;
        memberCache.put(ck, r);
        return r;
    }

    private String findByName(String owner, String name, Set<String> seen) {
        if (!seen.add(owner)) return null;
        Map<String, String> own = m.methods.get(owner);
        if (own != null) for (Map.Entry<String, String> e : own.entrySet()) if (e.getKey().startsWith(name + "(")) return e.getValue();
        String[] s = supers.get(owner);
        if (s != null) for (String p : s) { String r = p == null ? null : findByName(p, name, seen); if (r != null) return r; }
        return null;
    }

    /**
     * Remaps {@code in} to {@code out} (written to a temporary file, then moved into place).
     * @param in obfuscated jar
     * @param mappings Mojang mappings for that jar
     * @param out remapped jar
     * @return number of classes remapped
     * @throws IOException on I/O failure
     */
    public static int remap(File in, ProguardMappings mappings, File out) throws IOException {
        JarRemapper r = new JarRemapper(mappings);
        int n = 0;
        try (ZipFile z = new ZipFile(in)) {
            List<? extends ZipEntry> entries = Collections.list(z.entries());
            for (ZipEntry e : entries) {
                if (!e.getName().endsWith(".class")) continue;
                try (InputStream is = z.getInputStream(e)) {
                    ClassReader cr = new ClassReader(readAll(is));
                    String[] itf = cr.getInterfaces();
                    String[] s = new String[itf.length + 1];
                    s[0] = cr.getSuperName();
                    System.arraycopy(itf, 0, s, 1, itf.length);
                    r.supers.put(cr.getClassName(), s);
                }
            }
            File tmp = new File(out.getPath() + "." + java.util.UUID.randomUUID() + ".tmp"); // unique: instances may share the cache
            if (out.getParentFile() != null) out.getParentFile().mkdirs();
            Set<String> written = new HashSet<String>();
            try (JarOutputStream jo = new JarOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)))) {
                Manifest mf = new Manifest();
                mf.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
                ZipEntry me = z.getEntry("META-INF/MANIFEST.MF");
                if (me != null) try (InputStream is = z.getInputStream(me)) {
                    Manifest src = new Manifest(is);
                    mf.getMainAttributes().putAll(src.getMainAttributes()); // drop per-entry signature digests
                }
                mf.getMainAttributes().putValue("Keystone-Remapped", "mojang");
                put(jo, "META-INF/MANIFEST.MF", toBytes(mf));
                written.add("META-INF/MANIFEST.MF");
                for (ZipEntry e : entries) {
                    String name = e.getName();
                    if (e.isDirectory() || written.contains(name)) continue;
                    if (name.startsWith("META-INF/") && (name.endsWith(".SF") || name.endsWith(".RSA") || name.endsWith(".DSA") || name.endsWith(".EC"))) continue;
                    byte[] b;
                    try (InputStream is = z.getInputStream(e)) { b = readAll(is); }
                    if (name.endsWith(".class")) {
                        ClassReader cr = new ClassReader(b);
                        ClassWriter cw = new ClassWriter(0);
                        cr.accept(new ClassRemapper(cw, r), 0);
                        b = cw.toByteArray();
                        name = r.map(cr.getClassName()) + ".class";
                        n++;
                    }
                    if (written.add(name)) put(jo, name, b);
                }
            }
            if (out.exists() && !out.delete()) throw new IOException("cannot replace " + out);
            if (!tmp.renameTo(out)) throw new IOException("cannot move " + tmp + " to " + out);
        }
        return n;
    }

    private static byte[] toBytes(Manifest mf) throws IOException { ByteArrayOutputStream b = new ByteArrayOutputStream(); mf.write(b); return b.toByteArray(); }

    private static void put(JarOutputStream jo, String name, byte[] b) throws IOException {
        JarEntry je = new JarEntry(name);
        je.setTime(315532800000L); // fixed time: identical input gives an identical jar
        jo.putNextEntry(je);
        jo.write(b);
        jo.closeEntry();
    }

    /** @param in stream @return all its bytes @throws IOException on read failure */
    public static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int k;
        while ((k = in.read(buf)) > 0) b.write(buf, 0, k);
        return b.toByteArray();
    }

    /**
     * Command line: {@code JarRemapper <in.jar> <mappings.txt> <out.jar>} (used by the build).
     * @param args arguments
     * @throws IOException on failure
     */
    public static void main(String[] args) throws IOException {
        long t = System.currentTimeMillis();
        int n = remap(new File(args[0]), ProguardMappings.read(new File(args[1])), new File(args[2]));
        System.out.println("Remapped " + n + " classes in " + (System.currentTimeMillis() - t) + " ms -> " + args[2]);
    }
}
