package dev.keystone.checker;

import dev.keystone.manifest.Problem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class JarCheckerTest {
    @TempDir Path tmp;

    static final String MANIFEST = "{\"schema\":1,\"id\":\"testmod\",\"version\":\"1.0\",\"api\":\"*\","
            + "\"entrypoints\":{\"main\":\"com.ex.Main\"},"
            + "\"direct\":[{\"versions\":\"1.21.1\",\"entry\":\"com.ex.direct.Hooks\"}]}";

    static byte[] cls(String name, int version, String touches) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(version, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        if (touches != null) {
            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "f", "()V", null, null);
            mv.visitCode();
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, touches, "g", "()V", false);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
        cw.visitEnd();
        return cw.toByteArray();
    }

    File jar(String manifest, Object... entries) throws Exception {
        File f = tmp.resolve("mod.jar").toFile();
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) {
            if (manifest != null) { z.putNextEntry(new ZipEntry("keystone.mod.json")); z.write(manifest.getBytes(StandardCharsets.UTF_8)); }
            for (int i = 0; i < entries.length; i += 2) { z.putNextEntry(new ZipEntry((String) entries[i])); z.write((byte[]) entries[i + 1]); }
        }
        return f;
    }

    @Test void cleanJarPasses() throws Exception {
        List<Problem> ps = JarChecker.check(jar(MANIFEST,
                "com/ex/Main.class", cls("com/ex/Main", Opcodes.V1_8, "dev/keystone/api/registry/Registries"),
                "com/ex/direct/Hooks.class", cls("com/ex/direct/Hooks", Opcodes.V1_8, "net/minecraft/world/level/Level")));
        assertTrue(ps.isEmpty(), ps.toString());
    }

    @Test void flagsMinecraftReferenceOutsideDirectModule() throws Exception {
        List<Problem> ps = JarChecker.check(jar(MANIFEST,
                "com/ex/Main.class", cls("com/ex/Main", Opcodes.V1_8, "net/minecraft/world/item/Items")));
        assertEquals(1, ps.size());
        assertTrue(ps.get(0).message().contains("net.minecraft.world.item.Items"));
    }

    @Test void flagsNewerBytecode() throws Exception {
        List<Problem> ps = JarChecker.check(jar(MANIFEST, "com/ex/Main.class", cls("com/ex/Main", Opcodes.V17, null)));
        assertTrue(ps.get(0).message().contains("Compiled for Java 17"), ps.toString());
    }

    @Test void missingManifestAndCli() throws Exception {
        File f = jar(null);
        assertTrue(JarChecker.check(f).get(0).message().contains("No keystone.mod.json"));
        assertEquals(1, Main.run(new String[]{f.getPath()}));
        assertEquals(2, Main.run(new String[0]));
    }
}
