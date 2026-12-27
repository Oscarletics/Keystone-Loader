package dev.keystone.adapter.v26;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.util.CheckClassAdapter;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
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

    /** 26.4 command permission hooks must leave valid frames and call the legacy predicate. */
    @Test void keepsLegacyRequirementsOn264() throws Exception {
        Path jar = Path.of(System.getProperty("user.dir")).resolve(".cache/minecraft/26.4/game.jar");
        if (!Files.isRegularFile(jar)) jar = Path.of(System.getProperty("user.dir")).resolve("../.cache/minecraft/26.4/game.jar");
        assertTrue(Files.isRegularFile(jar), "26.4 game.jar missing at " + jar);
        ServerTransformer t = new ServerTransformer();
        try (ZipFile z = new ZipFile(jar.toFile())) {
            byte[] box = t.transform(ServerTransformer.COMMAND_BOX, entry(z, ServerTransformer.COMMAND_BOX));
            byte[] ctx = t.transform(ServerTransformer.PARSE_CONTEXT, entry(z, ServerTransformer.PARSE_CONTEXT));
            assertTrue(calls(box, "canNodeRun").contains("java/util/function/Predicate.test"));
            assertTrue(calls(box, "convertNodePermissionCheck").contains("dev/keystone/compat/LegacyRequirement"));
            assertTrue(calls(ctx, "of").contains("dev/keystone/compat/LegacyRequirement.remember"));
            assertValid(box, "canNodeRun");
            assertValid(box, "convertNodePermissionCheck");
            assertValid(ctx, "of");
            byte[] source = t.transform(ServerTransformer.COMMAND_SOURCE, entry(z, ServerTransformer.COMMAND_SOURCE));
            assertEquals(1, interfaces(source, ServerTransformer.SUGGESTION_PROVIDER));
        }
        try (ZipFile z = new ZipFile(System.getProperty("keystone.gameJar"))) {
            byte[] source = t.transform(ServerTransformer.COMMAND_SOURCE, entry(z, ServerTransformer.COMMAND_SOURCE));
            assertEquals(1, interfaces(source, ServerTransformer.SUGGESTION_PROVIDER));
        }
    }

    /** 26.4 dropped the concrete return type. The old descriptor is added once, and 26.3 is left alone. */
    @Test void bridgesLegacyArgumentFactories() throws Exception {
        String block = "net/minecraft/commands/arguments/coordinates/BlockPosArgument";
        String vec = "net/minecraft/commands/arguments/coordinates/Vec3Argument";
        String entity = "net/minecraft/commands/arguments/EntityArgument";
        String item = "net/minecraft/commands/arguments/item/ItemArgument";
        ServerTransformer t = new ServerTransformer();
        Path jar = Path.of(System.getProperty("user.dir")).resolve(".cache/minecraft/26.4/game.jar");
        if (!Files.isRegularFile(jar)) jar = Path.of(System.getProperty("user.dir")).resolve("../.cache/minecraft/26.4/game.jar");
        assertTrue(Files.isRegularFile(jar), "26.4 game.jar missing at " + jar);
        try (ZipFile z = new ZipFile(jar.toFile())) {
            byte[] blockOut = t.transform(block, entry(z, block));
            assertEquals(1, methods(blockOut, "blockPos", "()L" + block + ";"));
            assertValid(blockOut, "blockPos");
            byte[] vecOut = t.transform(vec, entry(z, vec));
            assertEquals(1, methods(vecOut, "vec3", "()L" + vec + ";"));
            assertEquals(1, methods(vecOut, "vec3", "(Z)L" + vec + ";"));
            byte[] entityOut = t.transform(entity, entry(z, entity));
            assertEquals(1, methods(entityOut, "entity", "()L" + entity + ";"));
            assertEquals(1, methods(entityOut, "entities", "()L" + entity + ";"));
            assertEquals(1, methods(entityOut, "players", "()L" + entity + ";"));
            assertEquals(0, methods(entityOut, "player", "()L" + entity + ";"));
            byte[] itemOut = t.transform(item, entry(z, item));
            assertEquals(1, methods(itemOut, "item", "(Lnet/minecraft/commands/CommandBuildContext;)L" + item + ";"));
        }
        try (ZipFile z = new ZipFile(System.getProperty("keystone.gameJar"))) {
            byte[] blockOut = t.transform(block, entry(z, block));
            assertEquals(1, methods(blockOut, "blockPos", "()L" + block + ";"));
        }
    }

    /** 26.4 place plays a Holder from getPlaceSound(BlockSoundSet). That invoke becomes BlockSounds.placeSoundHolder. */
    @Test void redirects264PlaceSound() throws Exception {
        String item = ServerTransformer.BLOCK_ITEM;
        ServerTransformer t = new ServerTransformer();
        assertTrue(t.handles(item));
        for (String version : new String[] {"26.4", "26.4.1"}) {
            Path jar = gameJar(version);
            try (ZipFile z = new ZipFile(jar.toFile())) {
                byte[] out = t.transform(item, entry(z, item));
                assertPlaceSoundRedirect(out);
                assertValid(out, "place");
            }
        }
        try (ZipFile z = new ZipFile(System.getProperty("keystone.gameJar"))) {
            byte[] out = t.transform(item, entry(z, item));
            assertFalse(calls(out, "place").contains("dev/keystone/compat/neoforge/BlockSounds.placeSoundHolder"),
                    "26.3 place should keep getPlaceSound(BlockState)");
            assertTrue(calls(out, "place").contains("net/minecraft/world/item/BlockItem.getPlaceSound"));
            assertValid(out, "place");
        }
        Path classes = Path.of("build/classes/java/main");
        for (String name : new String[] {
                "net/neoforged/neoforge/common/extensions/IBlockExtension.class",
                "net/neoforged/neoforge/common/extensions/IBlockStateExtension.class"}) {
            byte[] bytes = Files.readAllBytes(classes.resolve(name));
            assertFalse(new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1).contains("net/minecraft/world/level/block/SoundType"), name);
            String[] desc = {null};
            new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public MethodVisitor visitMethod(int a, String m, String d, String s, String[] e) {
                    if (m.equals("getSoundType")) desc[0] = d;
                    return null;
                }
            }, 0);
            assertNotNull(desc[0], name);
            assertTrue(desc[0].endsWith(")Ljava/lang/Object;"), desc[0]);
        }
    }

    private static Path gameJar(String version) {
        Path jar = Path.of(System.getProperty("user.dir")).resolve(".cache/minecraft/" + version + "/game.jar");
        if (!Files.isRegularFile(jar)) jar = Path.of(System.getProperty("user.dir")).resolve("../.cache/minecraft/" + version + "/game.jar");
        assertTrue(Files.isRegularFile(jar), version + " game.jar missing at " + jar);
        return jar;
    }

    private static void assertPlaceSoundRedirect(byte[] bytes) {
        ClassNode cn = new ClassNode();
        new ClassReader(bytes).accept(cn, 0);
        MethodInsnNode call = null;
        for (MethodNode mn : cn.methods) {
            if (!mn.name.equals("place")) continue;
            for (AbstractInsnNode in : mn.instructions) {
                if (!(in instanceof MethodInsnNode m)) continue;
                if (m.name.equals("getPlaceSound") && m.desc.contains("BlockSoundSet"))
                    fail("place still calls getPlaceSound(BlockSoundSet)");
                if (m.name.equals("placeSoundHolder")) call = m;
            }
        }
        assertNotNull(call, "placeSoundHolder call missing");
        assertEquals("dev/keystone/compat/neoforge/BlockSounds", call.owner);
        assertTrue(call.desc.endsWith(")Lnet/minecraft/core/Holder;"), call.desc);
        int[] locals = {6, 4, 5, 8};
        AbstractInsnNode prev = call.getPrevious();
        for (int local : locals) {
            assertInstanceOf(VarInsnNode.class, prev);
            VarInsnNode v = (VarInsnNode) prev;
            assertEquals(Opcodes.ALOAD, v.getOpcode());
            assertEquals(local, v.var);
            prev = prev.getPrevious();
        }
    }

    private static int methods(byte[] bytes, String name, String desc) {
        int[] n = {0};
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override public MethodVisitor visitMethod(int a, String m, String d, String s, String[] e) {
                if (m.equals(name) && d.equals(desc)) n[0]++;
                return null;
            }
        }, 0);
        return n[0];
    }

    private static int interfaces(byte[] bytes, String internal) {
        int[] n = {0};
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override public void visit(int v, int a, String name, String sig, String superName, String[] ifaces) {
                if (ifaces != null) for (String i : ifaces) if (i.equals(internal)) n[0]++;
            }
        }, 0);
        return n[0];
    }

    private static byte[] entry(ZipFile z, String name) throws Exception {
        try (InputStream is = z.getInputStream(z.getEntry(name + ".class"))) { return is.readAllBytes(); }
    }

    private static Set<String> calls(byte[] b, String method) {
        Set<String> found = new HashSet<>();
        new ClassReader(b).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override public MethodVisitor visitMethod(int a, String m, String d, String s, String[] e) {
                if (!m.equals(method)) return null;
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override public void visitMethodInsn(int op, String owner, String name, String desc, boolean itf) {
                        found.add(owner + "." + name);
                    }
                    @Override public void visitTypeInsn(int op, String type) { found.add(type); }
                };
            }
        }, 0);
        return found;
    }

    private static void assertValid(byte[] bytes, String method) throws Exception {
        ClassNode cn = new ClassNode();
        new ClassReader(bytes).accept(new CheckClassAdapter(cn, false), 0);
        Analyzer<BasicValue> analyzer = new Analyzer<>(new BasicInterpreter());
        for (MethodNode mn : cn.methods) if (mn.name.equals(method)) analyzer.analyze(cn.name, mn);
    }
}
