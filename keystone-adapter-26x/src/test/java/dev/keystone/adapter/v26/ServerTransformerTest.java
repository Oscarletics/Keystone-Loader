package dev.keystone.adapter.v26;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.*;

import java.io.InputStream;
import java.util.*;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

/** Applies the transformer to the real 26.x classes and checks every hook landed. */
class ServerTransformerTest {
    static Set<String> hookCalls(byte[] b) {
        Set<String> calls = new HashSet<>();
        new ClassReader(b).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override public MethodVisitor visitMethod(int a, String m, String d, String s, String[] e) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override public void visitMethodInsn(int op, String owner, String name, String desc, boolean itf) {
                        if (owner.equals("dev/keystone/adapter/v26/Hooks")) calls.add(m + "->" + name);
                    }
                };
            }
        }, 0);
        return calls;
    }

    @Test void injectsAllHooks() throws Exception {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(ServerTransformer.REGISTRIES, "freeze->beforeRegistryFreeze");
        expected.put(ServerTransformer.DEDICATED, "initServer->onServerInit");
        expected.put(ServerTransformer.SERVER, "tickServer->onServerTick");
        expected.put(ServerTransformer.COMMANDS, "<init>->onCommands");
        expected.put(ServerTransformer.GAME_MODE, "destroyBlock->onBlockBreak");
        ServerTransformer t = new ServerTransformer();
        try (ZipFile z = new ZipFile(System.getProperty("keystone.gameJar"))) {
            for (Map.Entry<String, String> e : expected.entrySet()) {
                assertTrue(t.handles(e.getKey()));
                byte[] in;
                try (InputStream is = z.getInputStream(z.getEntry(e.getKey() + ".class"))) { in = is.readAllBytes(); }
                byte[] out = t.transform(e.getKey(), in);
                assertTrue(hookCalls(out).contains(e.getValue()), e.getKey() + " missing " + e.getValue());
            }
        }
        assertFalse(t.handles("net/minecraft/world/item/Item"));
    }
}
