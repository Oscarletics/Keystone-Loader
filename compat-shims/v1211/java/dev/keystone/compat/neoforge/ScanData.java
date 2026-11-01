package dev.keystone.compat.neoforge;

import java.io.File;
import java.io.InputStream;
import java.lang.annotation.ElementType;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.objectweb.asm.*;

/** Builds NeoForge's {@link ModFileScanData} for converted mods by reading their class annotations. */
public final class ScanData {
    private static final Map<File, ModFileScanData> CACHE = new HashMap<>();
    private ScanData() {}

    public static synchronized List<ModFileScanData> all() {
        List<ModFileScanData> r = new ArrayList<>();
        for (dev.keystone.loader.compat.ConvertedMod m : dev.keystone.loader.compat.CompatSupport.loaded())
            if (m.loader.equals("neoforge") || m.loader.equals("forge")) r.add(CACHE.computeIfAbsent(m.jar, ScanData::scan));
        return r;
    }

    private static ModFileScanData scan(File jar) {
        ModFileScanData d = new ModFileScanData();
        try (ZipFile z = new ZipFile(jar)) {
            for (ZipEntry e : Collections.list(z.entries())) {
                if (!e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
                try (InputStream in = z.getInputStream(e)) { new ClassReader(in).accept(new V(d), ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES); }
                catch (RuntimeException bad) { /* unreadable class: skip */ }
            }
        } catch (java.io.IOException e) { dev.keystone.loader.KeystoneLoader.logError("Could not scan " + jar + ": " + e); }
        return d;
    }

    private static final class V extends ClassVisitor {
        final ModFileScanData d; Type self;
        V(ModFileScanData d) { super(Opcodes.ASM9); this.d = d; }
        @Override public void visit(int v, int a, String n, String s, String sup, String[] itf) {
            self = Type.getObjectType(n);
            Set<Type> is = new LinkedHashSet<>(); if (itf != null) for (String i : itf) is.add(Type.getObjectType(i));
            d.getClasses().add(new ModFileScanData.ClassData(self, sup == null ? null : Type.getObjectType(sup), is));
        }
        private AnnotationVisitor ann(String desc, ElementType t, String member) {
            Map<String, Object> values = new LinkedHashMap<>();
            d.getAnnotations().add(new ModFileScanData.AnnotationData(Type.getType(desc), t, self, member, values));
            return new Values(values);
        }
        @Override public AnnotationVisitor visitAnnotation(String desc, boolean vis) { return ann(desc, ElementType.TYPE, self.getClassName()); }
        @Override public FieldVisitor visitField(int a, String n, String desc, String s, Object v) {
            return new FieldVisitor(Opcodes.ASM9) { @Override public AnnotationVisitor visitAnnotation(String ad, boolean vis) { return ann(ad, ElementType.FIELD, n); } };
        }
        @Override public MethodVisitor visitMethod(int a, String n, String desc, String s, String[] ex) {
            return new MethodVisitor(Opcodes.ASM9) { @Override public AnnotationVisitor visitAnnotation(String ad, boolean vis) { return ann(ad, ElementType.METHOD, n + desc); } };
        }
    }

    private static final class Values extends AnnotationVisitor {
        final Map<String, Object> m;
        Values(Map<String, Object> m) { super(Opcodes.ASM9); this.m = m; }
        @Override public void visit(String n, Object v) { m.put(n, v); }
        @Override public void visitEnum(String n, String desc, String v) { m.put(n, v); }
        @Override public AnnotationVisitor visitArray(String n) {
            List<Object> l = new ArrayList<>(); m.put(n, l);
            return new AnnotationVisitor(Opcodes.ASM9) {
                @Override public void visit(String x, Object v) { l.add(v); }
                @Override public void visitEnum(String x, String desc, String v) { l.add(v); }
            };
        }
    }
}
