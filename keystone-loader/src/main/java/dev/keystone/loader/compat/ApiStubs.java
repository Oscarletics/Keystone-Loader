package dev.keystone.loader.compat;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/**
 * Build-time tool: makes signature-only stand-ins for the parts of another loader's API (NeoForge, Forge) that Keystone
 * has not reimplemented by hand. Each stub keeps the class shape (supertypes, fields, method signatures) so converted
 * mods link and load; any method body throws an UnsupportedOperationException naming the missing piece, so a mod that
 * really calls it fails with a clear message instead of a NoClassDefFoundError. No code of the reference jar is kept.
 * Enum constants are recreated so switches and lookups work.
 *
 * <p>Usage: {@code ApiStubs <reference.jar> <handwritten classes dir> <out dir> <loader name> <prefix>...}
 */
public final class ApiStubs {
    private ApiStubs() {}

    public static void main(String[] a) throws IOException {
        File ref = new File(a[0]); Path have = Paths.get(a[1]); Path out = Paths.get(a[2]); String loaderName = a[3];
        List<String> prefixes = Arrays.asList(a).subList(4, a.length);
        int n = 0, skipped = 0, merged = 0;
        List<String> partial = new ArrayList<>();
        try (ZipFile z = new ZipFile(ref)) {
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                String name = e.getName();
                if (!name.endsWith(".class") || name.endsWith("module-info.class") || name.endsWith("package-info.class")) continue;
                String cls = name.substring(0, name.length() - 6);
                if (prefixes.stream().noneMatch(cls::startsWith)) continue;
                if (cls.contains("/mixin/") || cls.contains("/internal/") || cls.contains("/coremod/")) continue;
                byte[] b;
                try (InputStream in = z.getInputStream(e)) { b = dev.keystone.loader.remap.JarRemapper.readAll(in); }
                ClassNode cn = new ClassNode();
                new ClassReader(b).accept(cn, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                if ((cn.access & Opcodes.ACC_SYNTHETIC) != 0) continue;
                Path p = out.resolve(name);
                Path own = have.resolve(name);
                if (Files.exists(own)) {
                    byte[] mine = Files.readAllBytes(own);
                    if (!isPartial(mine)) { skipped++; continue; }
                    Files.createDirectories(p.getParent());
                    Files.write(p, merge(mine, stub(cn, loaderName)));
                    partial.add(name);
                    merged++;
                    continue;
                }
                Files.createDirectories(p.getParent());
                Files.write(p, stub(cn, loaderName));
                n++;
            }
        }
        // the build packs these merged classes instead of the compiled partial ones
        Files.createDirectories(out);
        Files.write(out.resolveSibling(out.getFileName() + "-partial.txt"), partial);
        System.out.println("API stubs: " + n + " generated, " + merged + " completed (@StubRest), " + skipped + " covered by Keystone's own classes");
    }

    static final String PARTIAL = "Ldev/keystone/compat/StubRest;";

    static boolean isPartial(byte[] b) {
        ClassNode cn = new ClassNode();
        new ClassReader(b).accept(cn, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return cn.invisibleAnnotations != null && cn.invisibleAnnotations.stream().anyMatch(a -> a.desc.equals(PARTIAL));
    }

    /** Keystone's own class plus a throwing stub for each reference member it does not declare. */
    static byte[] merge(byte[] mine, byte[] stub) {
        ClassNode own = new ClassNode();
        new ClassReader(mine).accept(own, 0);
        ClassNode ref = new ClassNode();
        new ClassReader(stub).accept(ref, 0);
        Set<String> fields = new HashSet<>(), methods = new HashSet<>();
        for (FieldNode f : own.fields) fields.add(f.name);
        for (MethodNode m : own.methods) methods.add(m.name + m.desc);
        for (FieldNode f : ref.fields) if (fields.add(f.name)) own.fields.add(f);
        for (MethodNode m : ref.methods) if (!m.name.equals("<clinit>") && methods.add(m.name + m.desc)) own.methods.add(m);
        own.invisibleAnnotations.removeIf(a -> a.desc.equals(PARTIAL));
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        own.accept(cw);
        return cw.toByteArray();
    }

    static byte[] stub(ClassNode cn, String loaderName) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES) {
            @Override protected String getCommonSuperClass(String x, String y) { return "java/lang/Object"; }
        };
        boolean isEnum = (cn.access & Opcodes.ACC_ENUM) != 0 && "java/lang/Enum".equals(cn.superName);
        boolean isInterface = (cn.access & Opcodes.ACC_INTERFACE) != 0;
        cw.visit(Opcodes.V17, cn.access & ~Opcodes.ACC_SUPER & (isEnum ? ~Opcodes.ACC_ABSTRACT : ~0) | (isInterface ? 0 : Opcodes.ACC_SUPER), cn.name, cn.signature, cn.superName, cn.interfaces.toArray(new String[0]));
        cw.visitSource("Keystone API stub", null);
        if (cn.innerClasses != null) for (InnerClassNode ic : cn.innerClasses) cw.visitInnerClass(ic.name, ic.outerName, ic.innerName, ic.access);
        if (cn.nestHostClass != null) { /* nest attributes dropped: stubs never touch private members */ }
        List<String> constants = new ArrayList<>();
        for (FieldNode f : cn.fields) {
            if ((f.access & Opcodes.ACC_SYNTHETIC) != 0 && !f.name.equals("$VALUES")) continue;
            if (isEnum && (f.access & Opcodes.ACC_ENUM) != 0) constants.add(f.name);
            cw.visitField(f.access, f.name, f.desc, f.signature, f.value).visitEnd();
        }
        boolean hasValuesField = cn.fields.stream().anyMatch(f -> f.name.equals("$VALUES"));
        String what = cn.name.replace('/', '.').replace('$', '.');
        for (MethodNode m : cn.methods) {
            if ((m.access & Opcodes.ACC_SYNTHETIC) != 0 && (m.access & Opcodes.ACC_BRIDGE) == 0) continue;
            if (m.name.equals("<clinit>")) continue;
            if (isEnum) m.access &= ~Opcodes.ACC_ABSTRACT; // constant bodies are not recreated: an abstract enum could not be instantiated
            MethodVisitor mv = cw.visitMethod(m.access & ~Opcodes.ACC_NATIVE, m.name, m.desc, m.signature, m.exceptions == null ? null : m.exceptions.toArray(new String[0]));
            if ((m.access & Opcodes.ACC_ABSTRACT) != 0) { mv.visitEnd(); continue; }
            mv.visitCode();
            if (isEnum && m.name.equals("values") && m.desc.equals("()[L" + cn.name + ";") && hasValuesField) {
                mv.visitFieldInsn(Opcodes.GETSTATIC, cn.name, "$VALUES", "[L" + cn.name + ";");
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "[L" + cn.name + ";", "clone", "()Ljava/lang/Object;", false);
                mv.visitTypeInsn(Opcodes.CHECKCAST, "[L" + cn.name + ";");
                mv.visitInsn(Opcodes.ARETURN);
            } else if (isEnum && m.name.equals("valueOf") && m.desc.equals("(Ljava/lang/String;)L" + cn.name + ";")) {
                mv.visitLdcInsn(Type.getObjectType(cn.name));
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Enum", "valueOf", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;", false);
                mv.visitTypeInsn(Opcodes.CHECKCAST, cn.name);
                mv.visitInsn(Opcodes.ARETURN);
            } else {
                mv.visitTypeInsn(Opcodes.NEW, "java/lang/UnsupportedOperationException");
                mv.visitInsn(Opcodes.DUP);
                mv.visitLdcInsn("Keystone does not implement " + loaderName + "'s " + what + (m.name.equals("<init>") ? " constructor" : "." + m.name + "()") + " yet");
                mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/UnsupportedOperationException", "<init>", "(Ljava/lang/String;)V", false);
                mv.visitInsn(Opcodes.ATHROW);
            }
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
        if (isEnum) {
            // a private (String, int) constructor and a static initializer recreating the constants
            MethodVisitor k = cw.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC, "<init>", "(Ljava/lang/String;ILjava/lang/Void;)V", null, null);
            k.visitCode(); k.visitVarInsn(Opcodes.ALOAD, 0); k.visitVarInsn(Opcodes.ALOAD, 1); k.visitVarInsn(Opcodes.ILOAD, 2);
            k.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Enum", "<init>", "(Ljava/lang/String;I)V", false);
            k.visitInsn(Opcodes.RETURN); k.visitMaxs(0, 0); k.visitEnd();
            MethodVisitor s = cw.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            s.visitCode();
            for (int i = 0; i < constants.size(); i++) {
                s.visitTypeInsn(Opcodes.NEW, cn.name); s.visitInsn(Opcodes.DUP); s.visitLdcInsn(constants.get(i)); s.visitLdcInsn(i); s.visitInsn(Opcodes.ACONST_NULL);
                s.visitMethodInsn(Opcodes.INVOKESPECIAL, cn.name, "<init>", "(Ljava/lang/String;ILjava/lang/Void;)V", false);
                s.visitFieldInsn(Opcodes.PUTSTATIC, cn.name, constants.get(i), "L" + cn.name + ";");
            }
            if (hasValuesField) {
                s.visitLdcInsn(constants.size()); s.visitTypeInsn(Opcodes.ANEWARRAY, cn.name);
                for (int i = 0; i < constants.size(); i++) { s.visitInsn(Opcodes.DUP); s.visitLdcInsn(i); s.visitFieldInsn(Opcodes.GETSTATIC, cn.name, constants.get(i), "L" + cn.name + ";"); s.visitInsn(Opcodes.AASTORE); }
                s.visitFieldInsn(Opcodes.PUTSTATIC, cn.name, "$VALUES", "[L" + cn.name + ";");
            }
            s.visitInsn(Opcodes.RETURN); s.visitMaxs(0, 0); s.visitEnd();
        }
        cw.visitEnd();
        return cw.toByteArray();
    }
}
