package dev.keystone.loader.compat;

import org.objectweb.asm.*;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Keystone's own access widening for Forge/NeoForge mods, derived from the mods themselves instead of a copy of the
 * loader's access transformer file. Forge and NeoForge open some vanilla members to their mods; a mod compiled against
 * them can then reference members that are not accessible in the plain game. This reads every converted mod's
 * bytecode and opens exactly the vanilla classes and members the mods use but cannot reach:
 * <ul>
 * <li>a non-public class it references, extends or implements</li>
 * <li>a field, method or constructor it references that is private, package-private (other package) or protected
 * (from a class that is not a subclass, or on another object)</li>
 * <li>a final field it writes, a final class it extends, a final method it overrides</li>
 * <li>a private or package-private method it overrides (opened to protected, so the override takes effect)</li>
 * </ul>
 * Mixin classes are checked as if their code ran in their first target class.
 */
final class AccessNeeds {
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";

    /** What we know of a class: access, super, interfaces, members by name+desc (fields as name+":"). */
    static final class Info {
        int access; String name, superName; String[] interfaces = new String[0];
        final Map<String, Integer> fields = new HashMap<String, Integer>(), methods = new HashMap<String, Integer>();
        final Map<String, Integer> inner = new HashMap<String, Integer>(); // nested class access from InnerClasses
        boolean vanilla;
    }

    private final Function<String, byte[]> vanilla;
    private final Map<String, Info> mods = new HashMap<String, Info>();
    private final Map<String, Info> cache = new HashMap<String, Info>();
    private final AccessRules rules;
    // dedup: key -> strongest request
    private final Map<String, Integer> wanted = new LinkedHashMap<String, Integer>();
    private int count;

    AccessNeeds(AccessRules rules, Function<String, byte[]> vanilla) { this.rules = rules; this.vanilla = vanilla; }

    static boolean isVanilla(String n) { return n != null && (n.startsWith("net/minecraft/") || n.startsWith("com/mojang/")); }

    /** Reads all classes of the given jars (first pass) and then checks their references (second pass). */
    int run(List<File> jars) {
        List<byte[]> all = new ArrayList<byte[]>();
        for (File f : jars) try (ZipFile z = new ZipFile(f)) {
            for (ZipEntry e : Collections.list(z.entries())) {
                if (e.isDirectory() || !e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
                try (InputStream in = z.getInputStream(e)) {
                    byte[] b = dev.keystone.loader.remap.JarRemapper.readAll(in);
                    try { Info i = info(b); if (!isVanilla(i.name)) { mods.put(i.name, i); all.add(b); } } catch (RuntimeException bad) { /* not a class we can read */ }
                }
            }
        } catch (IOException e) { dev.keystone.loader.KeystoneLoader.logError("Could not scan " + f + " for access needs: " + e); }
        for (byte[] b : all) try { check(b); } catch (RuntimeException e) { /* skip unreadable */ }
        for (Map.Entry<String, Integer> e : wanted.entrySet()) apply(e.getKey(), e.getValue());
        return count;
    }

    private static Info info(byte[] b) {
        final Info i = new Info();
        new ClassReader(b).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override public void visit(int v, int a, String n, String s, String sup, String[] itf) { i.access = a; i.name = n; i.superName = sup; if (itf != null) i.interfaces = itf; }
            @Override public void visitInnerClass(String n, String o, String in, int a) { i.inner.put(n, a); }
            @Override public FieldVisitor visitField(int a, String n, String d, String s, Object v) { i.fields.put(n + ":", a); return null; }
            @Override public MethodVisitor visitMethod(int a, String n, String d, String s, String[] e) { i.methods.put(n + d, a); return null; }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return i;
    }

    private Info get(String n) {
        if (n == null || n.startsWith("[")) return null;
        Info i = mods.get(n);
        if (i != null) return i;
        if (cache.containsKey(n)) return cache.get(n);
        byte[] b = isVanilla(n) ? vanilla.apply(n) : null;
        if (b != null) { i = info(b); i.vanilla = true; }
        cache.put(n, i);
        return i;
    }

    private boolean isSubclass(String c, String sup) {
        for (int guard = 0; c != null && guard < 64; guard++) {
            if (c.equals(sup)) return true;
            Info i = get(c);
            if (i == null) return false;
            c = i.superName;
        }
        return false;
    }

    private static String pkg(String n) { int i = n.lastIndexOf('/'); return i < 0 ? "" : n.substring(0, i); }

    /** Finds the class declaring a field (JVM order: class, interfaces, super). */
    private String fieldOwner(String c, String key, int depth) {
        Info i = get(c);
        if (i == null || depth > 64) return null;
        if (i.fields.containsKey(key)) return c;
        for (String itf : i.interfaces) { String r = fieldOwner(itf, key, depth + 1); if (r != null) return r; }
        return fieldOwner(i.superName, key, depth + 1);
    }
    /** Finds the class declaring a method (class, supers, then interfaces). */
    private String methodOwner(String c, String key, int depth) {
        for (String s = c; s != null && depth++ < 64; ) {
            Info i = get(s);
            if (i == null) return null;
            if (i.methods.containsKey(key)) return s;
            if (key.startsWith("<init>")) return null;
            s = i.superName;
        }
        return itfMethodOwner(c, key, 0);
    }
    private String itfMethodOwner(String c, String key, int depth) {
        Info i = get(c);
        if (i == null || depth > 64) return null;
        for (String itf : i.interfaces) { Info ii = get(itf); if (ii != null && ii.methods.containsKey(key)) return itf; String r = itfMethodOwner(itf, key, depth + 1); if (r != null) return r; }
        return i.superName == null ? null : itfMethodOwner(i.superName, key, depth + 1);
    }

    private void want(String key, int flags) { Integer o = wanted.get(key); wanted.put(key, o == null ? flags : o | flags); }
    private static final int PUB = 1, PROT = 2, UNFINAL = 4;

    /** Class access for a reference from {@code from}. */
    private void needClass(String from, String n) {
        while (n != null && n.startsWith("[")) n = n.substring(1);
        if (n != null && n.startsWith("L") && n.endsWith(";")) n = n.substring(1, n.length() - 1);
        if (!isVanilla(n)) return;
        Info i = get(n);
        if (i == null) return;
        int a = i.access;
        // a nested class's real access is in its InnerClasses entry
        Integer ia = i.inner.get(n);
        if (ia != null) a = ia;
        if ((a & Opcodes.ACC_PUBLIC) != 0) return;
        if ((a & Opcodes.ACC_PROTECTED) != 0 && n.indexOf('$') > 0 && isSubclass(from, n.substring(0, n.lastIndexOf('$')))) return;
        if ((a & Opcodes.ACC_PRIVATE) == 0 && (a & Opcodes.ACC_PROTECTED) == 0 && pkg(n).equals(pkg(from))) return;
        want("C " + n, PUB);
    }

    /** Member access for a reference from {@code from} (its effective class) via {@code owner} (the static type). */
    private void needMember(String from, String owner, String name, String desc, boolean field, boolean write, boolean special, boolean isStatic) {
        if (!isVanilla(owner)) {
            // a mod class may inherit the member from vanilla; still resolve
            Info oi = get(owner);
            if (oi == null) return;
        }
        String key = field ? name + ":" : name + desc;
        String decl = field ? fieldOwner(owner, key, 0) : methodOwner(owner, key, 0);
        if (decl == null || !isVanilla(decl)) return;
        needClass(from, decl);
        Info d = get(decl);
        int a = field ? d.fields.get(key) : d.methods.get(key);
        int need = 0;
        if (write && field && (a & Opcodes.ACC_FINAL) != 0) need |= UNFINAL;
        if ((a & Opcodes.ACC_PUBLIC) == 0) {
            boolean ok;
            if ((a & Opcodes.ACC_PRIVATE) != 0) ok = false;
            else if (pkg(decl).equals(pkg(from))) ok = true;
            else if ((a & Opcodes.ACC_PROTECTED) != 0)
            {
                Info fi = get(from);
                if (!isSubclass(from, decl)) ok = false;
                else if (isStatic) ok = true;
                else if (name.equals("<init>")) ok = special && fi != null && owner.equals(fi.superName); // super(...) only
                else ok = special || isSubclass(owner, from); // super.m() or on this class's type
            }
            else ok = false;
            if (!ok) need |= PUB;
        }
        if (need != 0) want((field ? "F " : "M ") + decl + " " + name + (field ? "" : " " + desc), need);
    }

    private void check(byte[] b) {
        final ClassReader cr = new ClassReader(b);
        final String self = cr.getClassName();
        final Info me = mods.get(self);
        final String[] eff = {self};
        final boolean[] mixin = {false};
        cr.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override public AnnotationVisitor visitAnnotation(String d, boolean vis) {
                if (!MIXIN.equals(d)) return null;
                mixin[0] = true;
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override public AnnotationVisitor visitArray(String n) {
                        return new AnnotationVisitor(Opcodes.ASM9) {
                            @Override public void visit(String n2, Object v) {
                                String t = v instanceof Type ? ((Type) v).getInternalName() : v instanceof String ? ((String) v).replace('.', '/') : null;
                                if (t != null && eff[0].equals(self)) eff[0] = t;
                            }
                        };
                    }
                };
            }
            @Override public void visitEnd() {
                if (mixin[0] || me == null) return;
                // hierarchy: super/interfaces, final classes, overrides
                needClass(self, me.superName);
                for (String itf : me.interfaces) needClass(self, itf);
                Info sup = get(me.superName);
                if (sup != null && sup.vanilla && (sup.access & Opcodes.ACC_FINAL) != 0) want("C " + me.superName, UNFINAL);
                for (Map.Entry<String, Integer> m : me.methods.entrySet()) {
                    int ma = m.getValue();
                    String key = m.getKey();
                    if ((ma & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC)) != 0 || key.startsWith("<")) continue;
                    String decl = methodOwner(me.superName, key, 0);
                    if (decl == null || !isVanilla(decl)) continue;
                    int a = get(decl).methods.get(key);
                    if ((a & Opcodes.ACC_STATIC) != 0) continue;
                    int need = 0;
                    if ((a & Opcodes.ACC_FINAL) != 0) need |= UNFINAL;
                    boolean pkgPrivate = (a & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED | Opcodes.ACC_PRIVATE)) == 0;
                    if ((a & Opcodes.ACC_PRIVATE) != 0 || (pkgPrivate && !pkg(decl).equals(pkg(self)))) need |= (ma & Opcodes.ACC_PUBLIC) != 0 ? PUB : PROT;
                    int p = key.indexOf('(');
                    if (need != 0) want("M " + decl + " " + key.substring(0, p) + " " + key.substring(p), need);
                }
            }
            @Override public MethodVisitor visitMethod(int a, String n, String d, String s, String[] e) {
                return new MethodVisitor(Opcodes.ASM9) {
                    final String from() { return eff[0]; }
                    boolean skip(String owner) { return mixin[0] && (owner.equals(eff[0]) || owner.equals(self)); }
                    @Override public void visitFieldInsn(int op, String o, String n2, String d2) {
                        if (skip(o)) return;
                        needClass(from(), o);
                        needMember(from(), o, n2, d2, true, op == Opcodes.PUTFIELD || op == Opcodes.PUTSTATIC, false, op == Opcodes.GETSTATIC || op == Opcodes.PUTSTATIC);
                    }
                    @Override public void visitMethodInsn(int op, String o, String n2, String d2, boolean itf) {
                        if (skip(o) || o.startsWith("[")) return;
                        needClass(from(), o);
                        needMember(from(), o, n2, d2, false, false, op == Opcodes.INVOKESPECIAL, op == Opcodes.INVOKESTATIC);
                    }
                    @Override public void visitTypeInsn(int op, String t) { if (!skip(t)) needClass(from(), t); }
                    @Override public void visitLdcInsn(Object v) { constant(v); }
                    @Override public void visitInvokeDynamicInsn(String n2, String d2, Handle bsm, Object... args) { for (Object x : args) constant(x); }
                    @Override public void visitMultiANewArrayInsn(String d2, int dims) { needClass(from(), d2); }
                    void constant(Object v) {
                        if (v instanceof Type && ((Type) v).getSort() == Type.OBJECT) needClass(from(), ((Type) v).getInternalName());
                        else if (v instanceof Handle) {
                            Handle h = (Handle) v;
                            if (skip(h.getOwner())) return;
                            int t = h.getTag();
                            boolean field = t <= Opcodes.H_PUTSTATIC;
                            needClass(from(), h.getOwner());
                            // method handles to protected members are checked like a call on another object: open them
                            needMember(from(), h.getOwner(), h.getName(), h.getDesc(), field, t == Opcodes.H_PUTFIELD || t == Opcodes.H_PUTSTATIC,
                                    t == Opcodes.H_INVOKESPECIAL || t == Opcodes.H_NEWINVOKESPECIAL, t == Opcodes.H_INVOKESTATIC || t == Opcodes.H_GETSTATIC || t == Opcodes.H_PUTSTATIC);
                        }
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
    }

    private void apply(String key, int f) {
        String[] p = key.split(" ");
        boolean open = (f & (PUB | PROT)) != 0, prot = (f & PUB) == 0;
        if (p[0].equals("C")) rules.openClass(p[1], (f & PUB) != 0, (f & UNFINAL) != 0);
        else if (p[0].equals("F")) rules.openField(p[1], p[2], open, (f & UNFINAL) != 0);
        else rules.openMethod(p[1], p[2], p[3], open, prot, (f & UNFINAL) != 0);
        count++;
        if (System.getProperty("keystone.debugAccess") != null) dev.keystone.loader.KeystoneLoader.log("  access: " + key + " " + f);
    }
}
