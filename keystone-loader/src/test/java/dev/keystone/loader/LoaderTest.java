package dev.keystone.loader;

import dev.keystone.loader.discovery.ModDiscovery;
import dev.keystone.loader.transform.ClassTransformer;
import dev.keystone.loader.transform.KeystoneClassLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.function.Supplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class LoaderTest {
    @TempDir Path tmp;

    /** class demo.Greeter implements Supplier { get() returns "hello" } */
    static byte[] greeter(String text) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "demo/Greeter", null, "java/lang/Object", new String[]{"java/util/function/Supplier"});
        MethodVisitor c = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        c.visitVarInsn(Opcodes.ALOAD, 0); c.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        c.visitInsn(Opcodes.RETURN); c.visitMaxs(0, 0); c.visitEnd();
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC, "get", "()Ljava/lang/Object;", null, null);
        m.visitLdcInsn(text); m.visitInsn(Opcodes.ARETURN); m.visitMaxs(0, 0); m.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    File jar(String name, Object... entries) throws Exception {
        File f = tmp.resolve(name).toFile();
        f.getParentFile().mkdirs();
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) {
            for (int i = 0; i < entries.length; i += 2) {
                z.putNextEntry(new ZipEntry((String) entries[i]));
                Object v = entries[i + 1];
                z.write(v instanceof String ? ((String) v).getBytes(StandardCharsets.UTF_8) : (byte[]) v);
            }
        }
        return f;
    }

    @Test @SuppressWarnings("unchecked")
    void transformsGameClasses() throws Exception {
        File game = jar("game.jar", "demo/Greeter.class", greeter("hello"));
        try (KeystoneClassLoader cl = new KeystoneClassLoader(new URL[]{game.toURI().toURL()}, getClass().getClassLoader())) {
            cl.addTransformer(new ClassTransformer() {
                public boolean handles(String n) { return n.equals("demo/Greeter"); }
                public byte[] transform(String n, byte[] b) { return greeter("transformed"); }
            });
            Class<?> c = cl.loadClass("demo.Greeter");
            assertSame(cl, c.getClassLoader());
            assertEquals("transformed", ((Supplier<Object>) c.getDeclaredConstructor().newInstance()).get());
            // shared packages come from the parent
            assertSame(KeystoneLoader.class, cl.loadClass(KeystoneLoader.class.getName()));
        }
    }

    @Test void discoversModsAndReportsOthers() throws Exception {
        String good = "{\"schema\":1,\"id\":\"good\",\"version\":\"1.0\",\"api\":\">=0.1\",\"entrypoints\":{\"main\":\"a.B\"}}";
        String needsOld = "{\"schema\":1,\"id\":\"pinned\",\"version\":\"1.0\",\"api\":\"*\",\"origin\":\"forge\",\"mcVersion\":\"1.20.1\",\"entrypoints\":{\"main\":\"a.B\"}}";
        jar("mods/a.jar", "keystone.mod.json", good);
        jar("mods/b.jar", "keystone.mod.json", needsOld);
        jar("mods/c.jar", "fabric.mod.json", "{}");
        ModDiscovery.Result r = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        assertEquals(1, r.mods().size());
        assertEquals("good", r.mods().get(0).manifest().id());
        assertTrue(r.fatal().toString().contains("only runs on that version, not 26.3"), r.fatal().toString());
        assertTrue(r.warnings().toString().contains("Fabric mod"), r.warnings().toString());
    }
}
