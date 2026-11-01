package dev.keystone.loader.compat;

import dev.keystone.loader.transform.ClassTransformer;
import org.objectweb.asm.*;

import java.util.*;

/**
 * Fabric access wideners and Forge access transformers, applied to Minecraft classes as they load. Converted mods have
 * already had their names translated to Mojang's, so both formats only need parsing here.
 */
public final class AccessRules implements ClassTransformer {
    private static final int OPEN = 1, EXTEND = 2, MUTABLE = 4;
    private final Map<String, Integer> classes = new HashMap<String, Integer>();
    private final Map<String, Integer> members = new HashMap<String, Integer>(); // owner.name+desc / owner.name: / owner.name(*

    /** @return number of rules */ public int size() { return classes.size() + members.size(); }

    /**
     * @param text access widener (v1/v2) or access transformer file
     * @param source file name, for messages
     */
    public void add(String text, String source) {
        // Fabric access wideners; "classTweaker v1" is the same format under its 26.x name (".classtweaker" files)
        boolean aw = text.trim().startsWith("accessWidener") || text.trim().startsWith("classTweaker");
        for (String raw : text.split("\n")) {
            String l = raw.replaceAll("#.*", "").trim();
            if (l.isEmpty() || l.startsWith("accessWidener") || l.startsWith("classTweaker")) continue;
            String[] p = l.split("\\s+");
            if (aw) {
                String kind = p[0].replace("transitive-", "");
                int flag = kind.equals("accessible") ? OPEN : kind.equals("extendable") ? EXTEND | OPEN : kind.equals("mutable") ? MUTABLE : 0;
                if (p.length >= 3 && p[1].equals("class")) merge(classes, p[2], flag);
                else if (p.length >= 5 && p[1].equals("method")) { merge(members, p[2] + "." + p[3] + p[4], flag); merge(classes, p[2], 0); }
                else if (p.length >= 5 && p[1].equals("field")) { merge(members, p[2] + "." + p[3] + ":", flag); merge(classes, p[2], 0); }
            } else if (p.length >= 2) {
                int flag = (p[0].startsWith("public") || p[0].startsWith("protected")) ? OPEN : 0;
                if (p[0].endsWith("-f")) flag |= MUTABLE | EXTEND;
                String owner = p[1].replace('.', '/');
                if (p.length == 2) { merge(classes, owner, flag); continue; }
                String m = p[2];
                int paren = m.indexOf('(');
                merge(classes, owner, 0);
                if (paren > 0) merge(members, owner + "." + m, flag);
                else if (m.equals("*") || m.equals("*()")) merge(members, owner + ".*", flag);
                else merge(members, owner + "." + m + ":", flag);
            }
        }
    }

    private void merge(Map<String, Integer> m, String k, int f) {
        Integer o = m.get(k); m.put(k, o == null ? f : o | f);
        // a nested class's access also lives in its outer class's InnerClasses table
        if (m == classes && f != 0) for (int i = k.lastIndexOf('$'); i > 0; i = k.lastIndexOf('$', i - 1)) if (!classes.containsKey(k.substring(0, i))) classes.put(k.substring(0, i), 0);
    }

    @Override public boolean handles(String n) { return classes.containsKey(n); }

    @Override public byte[] transform(String name, byte[] bytes) {
        ClassReader cr = new ClassReader(bytes);
        ClassWriter cw = new ClassWriter(cr, 0);
        final int cf = classes.get(name);
        cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
            @Override public void visit(int v, int a, String n, String s, String sup, String[] itf) { super.visit(v, apply(a, cf, true), n, s, sup, itf); }
            @Override public void visitInnerClass(String n, String o, String in, int a) {
                Integer f = classes.get(n);
                super.visitInnerClass(n, o, in, f == null ? a : apply(a, f, true));
            }
            @Override public FieldVisitor visitField(int a, String n, String d, String s, Object v) {
                Integer f = members.get(name + "." + n + ":");
                Integer all = members.get(name + ".*");
                if (all != null) f = f == null ? all : f | all;
                return super.visitField(f == null ? a : apply(a, f, false), n, d, s, v);
            }
            @Override public MethodVisitor visitMethod(int a, String n, String d, String s, String[] e) {
                Integer f = members.get(name + "." + n + d);
                return super.visitMethod(f == null ? a : apply(a, f, false), n, d, s, e);
            }
        }, 0);
        return cw.toByteArray();
    }

    /**
     * Build tool: writes a copy of a jar with an access widener applied (used to compile Fabric API signatures).
     * @param args input jar, widener file, output jar
     * @throws java.io.IOException on failure
     */
    public static void main(String[] args) throws java.io.IOException {
        AccessRules r = new AccessRules();
        r.add(new String(java.nio.file.Files.readAllBytes(new java.io.File(args[1]).toPath()), java.nio.charset.StandardCharsets.UTF_8), args[1]);
        try (java.util.zip.ZipFile in = new java.util.zip.ZipFile(args[0]);
             java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(args[2]))) {
            for (java.util.zip.ZipEntry e : java.util.Collections.list(in.entries())) {
                if (e.isDirectory()) continue;
                byte[] b;
                try (java.io.InputStream s = in.getInputStream(e)) { b = dev.keystone.loader.remap.JarRemapper.readAll(s); }
                String n = e.getName();
                if (n.endsWith(".class") && r.handles(n.substring(0, n.length() - 6))) b = r.transform(n.substring(0, n.length() - 6), b);
                out.putNextEntry(new java.util.zip.ZipEntry(n));
                out.write(b);
                out.closeEntry();
            }
        }
    }

    private static int apply(int a, int f, boolean cls) {
        if ((f & OPEN) != 0) a = (a & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
        if ((f & (EXTEND | MUTABLE)) != 0) a &= ~Opcodes.ACC_FINAL;
        return a;
    }
}
