package dev.keystone.loader.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * What the running game provides: Minecraft (Mojang names), its libraries, and Keystone's compatibility classes in
 * the adapter. Used to tell which references of a converted mod resolve. Classes are parsed on demand.
 */
public final class CompatIndex implements AutoCloseable {
    final String mcVersion;
    private final List<File> jars;
    private final List<ZipFile> zips = new ArrayList<ZipFile>();
    private Map<String, ZipFile> where;
    private final Map<String, Info> parsed = new HashMap<String, Info>();
    private final String fingerprint;

    private static final class Info { String sup; String[] itf = new String[0]; final Set<String> members = new HashSet<String>(); }

    /**
     * @param mcVersion game version
     * @param jars game jar (Mojang names), libraries and the adapter jar
     * @param adapter the adapter jar (its contents key the conversion cache)
     */
    public CompatIndex(String mcVersion, List<File> jars, File adapter) {
        this.mcVersion = mcVersion; this.jars = jars;
        this.fingerprint = adapter == null ? "0" : Long.toHexString((adapter.length() * 31 + adapter.lastModified()) & 0xffffffffL);
    }

    String fingerprint() { return fingerprint; }

    private synchronized Map<String, ZipFile> where() {
        if (where != null) return where;
        where = new HashMap<String, ZipFile>();
        for (File f : jars) {
            if (!f.isFile() || !f.getName().endsWith(".jar")) continue;
            try {
                ZipFile z = new ZipFile(f); zips.add(z);
                for (ZipEntry e : Collections.list(z.entries())) {
                    String n = e.getName();
                    if (n.endsWith(".class") && !n.startsWith("META-INF/")) where.putIfAbsent(n.substring(0, n.length() - 6), z);
                }
            } catch (IOException ignored) { }
        }
        return where;
    }

    /** @param internal class @return true if the game, a library or the compatibility layer defines it */
    public boolean hasClass(String internal) { return internal.startsWith("java/") || internal.startsWith("javax/") || where().containsKey(internal); }

    /** @param owner class @param member name+desc (method) or name:desc (field) @return true if it, or a supertype, declares it */
    public boolean hasMember(String owner, String member) { return hasMember(owner, member, false); }

    /** @param exact methods must match their descriptor exactly (no name-only fallback) */
    public boolean hasMember(String owner, String member, boolean exact) {
        Deque<String> todo = new ArrayDeque<String>(Collections.singleton(owner));
        Set<String> seen = new HashSet<String>();
        String name = member.replaceAll("[:(].*", "");
        while (!todo.isEmpty()) {
            String c = todo.poll();
            if (!seen.add(c)) continue;
            if (c.startsWith("java/") || c.startsWith("javax/") || c.startsWith("jdk/")) { if (exact) continue; return true; } // JDK supertypes: trust them
            Info i = info(c);
            if (i == null) return true; // unknown supertype (e.g. another library): can't tell, don't warn
            if (i.members.contains(member)) return true;
            if (!exact && member.indexOf('(') > 0 && i.members.contains(name + "(*")) return true; // varargs/bridges: name-only match for methods
            if (i.sup != null) todo.add(i.sup);
            todo.addAll(Arrays.asList(i.itf));
        }
        return false;
    }

    /**
     * Descriptors of methods named {@code name} declared on {@code owner} itself (not supertypes).
     * Name-only markers ({@code name(*}) are not included. Unknown classes return an empty list.
     */
    public List<String> methodDescriptors(String owner, String name) {
        Info i = info(owner);
        List<String> out = new ArrayList<String>();
        if (i == null) return out;
        String prefix = name + "(";
        for (String mem : i.members) if (mem.startsWith(prefix) && mem.indexOf(')') > 0) out.add(mem.substring(name.length()));
        return out;
    }

    /** @return true if the class itself declares the method ("name(desc)" exact, or by name) — what mixin injectors need */
    public boolean declaresMethod(String owner, String method) {
        Info i = info(owner);
        if (i == null) return true;
        return method.contains("(") ? i.members.contains(method) : i.members.contains(method + "(*");
    }

    public boolean hasMethodNamed(String owner, String name) {
        Deque<String> todo = new ArrayDeque<String>(Collections.singleton(owner));
        Set<String> seen = new HashSet<String>();
        while (!todo.isEmpty()) {
            String c = todo.poll();
            if (!seen.add(c)) continue;
            Info i = info(c);
            if (i == null) continue;
            if (i.members.contains(name + "(*")) return true;
            if (i.sup != null) todo.add(i.sup);
            todo.addAll(Arrays.asList(i.itf));
        }
        return false;
    }

    private final Map<String, Map<String, Set<String>>> calls = new HashMap<String, Map<String, Set<String>>>();

    /**
     * @param method "name" or "name(desc)" @param target an @At INVOKE target "Lowner;name(desc)"
     * @return whether a method of that name (and descriptor) in {@code owner} contains that call; null if unknown
     */
    public synchronized Boolean invokes(String owner, String method, String target) {
        Map<String, Set<String>> m = calls.get(owner);
        if (m == null && !calls.containsKey(owner)) {
            ZipFile z = where().get(owner);
            if (z != null) try (InputStream in = z.getInputStream(z.getEntry(owner + ".class"))) {
                final Map<String, Set<String>> mm = m = new HashMap<String, Set<String>>();
                new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override public MethodVisitor visitMethod(int a, String n, String d, String s, String[] e) {
                        final Set<String> set = new HashSet<String>();
                        mm.put(n + d, set);
                        final Set<String> byName = mm.computeIfAbsent(n, k -> new HashSet<String>());
                        return new MethodVisitor(Opcodes.ASM9) {
                            @Override public void visitMethodInsn(int op, String o, String nm, String ds, boolean itf) {
                                String t = "L" + o + ";" + nm + ds; set.add(t); byName.add(t);
                            }
                        };
                    }
                }, ClassReader.SKIP_FRAMES);
            } catch (IOException ignored) { }
            calls.put(owner, m);
        }
        if (m == null) return null;
        Set<String> in = m.get(method);
        if (in == null) return null; // the method itself is judged elsewhere
        return in.contains(target);
    }

    private synchronized Info info(String c) {
        if (parsed.containsKey(c)) return parsed.get(c);
        Info info = null;
        ZipFile z = where().get(c);
        if (z != null) try (InputStream in = z.getInputStream(z.getEntry(c + ".class"))) {
            final Info i = info = new Info();
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public void visit(int v, int a, String n, String s, String sup, String[] itf) { i.sup = sup; if (itf != null) i.itf = itf; }
                @Override public MethodVisitor visitMethod(int a, String n, String d, String s, String[] e) { i.members.add(n + d); i.members.add(n + "(*"); return null; }
                @Override public FieldVisitor visitField(int a, String n, String d, String s, Object v) { i.members.add(n + ":" + d); return null; }
            }, ClassReader.SKIP_CODE);
        } catch (IOException ignored) { }
        parsed.put(c, info);
        return info;
    }

    @Override public void close() { for (ZipFile z : zips) try { z.close(); } catch (IOException ignored) { } }
}
