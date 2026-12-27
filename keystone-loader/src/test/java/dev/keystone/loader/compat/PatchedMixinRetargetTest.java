package dev.keystone.loader.compat;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.util.CheckClassAdapter;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Widened NeoForge @Inject descriptors are retargeted onto the vanilla overload when the extra slot is unused. */
class PatchedMixinRetargetTest {
    private static final String SPEC = "render(Ljava/lang/String;Ljava/lang/Object;)V";
    private static final String VANILLA = "render(Ljava/lang/String;)V";
    private static final String HANDLER = "(Ljava/lang/String;Ljava/lang/Object;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String HANDLER_VANILLA = "(Ljava/lang/String;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

    @Test
    void unusedExtraParameterIsDroppedOntoTheVanillaOverload() throws Exception {
        byte[] game = gameClass("(Ljava/lang/String;)V");
        try (CompatIndex index = indexOf(game)) {
            PatchedMixinRetarget.Result r = PatchedMixinRetarget.rewrite(mixin(false), index, NameMap.identity(), Collections.emptyMap(), "HideMixin");
            assertNotNull(r);
            assertEquals(1, r.warnings.size());
            assertTrue(r.warnings.get(0).contains("retargeted onto Renderer.render"), r.warnings.get(0));
            assertTrue(r.warnings.get(0).contains("java.lang.Object"), r.warnings.get(0));
            ClassNode cn = read(r.bytes);
            MethodNode hide = method(cn, "hide");
            assertEquals(HANDLER_VANILLA, hide.desc);
            assertEquals(VANILLA, injectTarget(hide));
            assertTrue(hide.localVariables.stream().noneMatch(lv -> lv.index == 2 && lv.name.equals("extra")));
            assertEquals(2, hide.localVariables.stream().filter(lv -> lv.name.equals("ci")).findFirst().orElseThrow().index);
            assertValid(r.bytes);
        }
    }

    @Test
    void aHandlerThatReadsTheExtraSlotIsLeftAlone() throws Exception {
        try (CompatIndex index = indexOf(gameClass("(Ljava/lang/String;)V"))) {
            assertNull(PatchedMixinRetarget.rewrite(mixin(true), index, NameMap.identity(), Collections.emptyMap(), "HideMixin"));
        }
    }

    @Test
    void anExactPatchedOverloadIsNotRewritten() throws Exception {
        byte[] game = gameClass("(Ljava/lang/String;)V", "(Ljava/lang/String;Ljava/lang/Object;)V");
        try (CompatIndex index = indexOf(game)) {
            assertNull(PatchedMixinRetarget.rewrite(mixin(false), index, NameMap.identity(), Collections.emptyMap(), "HideMixin"));
        }
    }

    @Test
    void farmersDelightBreakProgressMixinRetargets() throws Exception {
        File fd = new File("/workspace/qa/keystone-mixin-service/thirdparty/FarmersDelight-1.21.1-1.3.4.jar");
        assumeTrue(fd.isFile(), "Farmer's Delight jar is not on this machine");
        String vanilla = "renderBreakingTexture(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;"
                + "Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;)V";
        ClassNode stub = new ClassNode();
        stub.version = Opcodes.V1_8;
        stub.access = Opcodes.ACC_PUBLIC;
        stub.name = "net/minecraft/client/renderer/block/BlockRenderDispatcher";
        stub.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "renderBreakingTexture", vanilla.substring("renderBreakingTexture".length()), null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 0;
        m.maxLocals = 6;
        stub.methods.add(m);
        byte[] cls;
        try (ZipFile z = new ZipFile(fd)) {
            cls = z.getInputStream(z.getEntry("vectorwing/farmersdelight/common/mixin/HideBlockBreakProgressMixin.class")).readAllBytes();
        }
        try (CompatIndex index = indexOf(bytes(stub))) {
            PatchedMixinRetarget.Result r = PatchedMixinRetarget.rewrite(cls, index, NameMap.identity(), Collections.emptyMap(), "HideBlockBreakProgressMixin");
            assertNotNull(r);
            assertTrue(r.warnings.get(0).contains("BlockRenderDispatcher.renderBreakingTexture"), r.warnings.get(0));
            assertTrue(r.warnings.get(0).contains("net.neoforged.neoforge.client.model.data.ModelData"), r.warnings.get(0));
            ClassNode cn = read(r.bytes);
            MethodNode hide = method(cn, "hideBlockDamage");
            assertFalse(hide.desc.contains("ModelData"), hide.desc);
            assertEquals(vanilla, injectTarget(hide));
            assertValid(r.bytes);
        }
    }

    private static byte[] mixin(boolean readExtra) {
        ClassNode cn = new ClassNode();
        cn.version = Opcodes.V1_8;
        cn.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT;
        cn.name = "ex/HideMixin";
        cn.superName = "java/lang/Object";
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = 1;
        init.maxLocals = 1;
        cn.methods.add(init);

        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "hide", HANDLER, null, null);
        LabelNode start = new LabelNode();
        LabelNode ret = new LabelNode();
        LabelNode end = new LabelNode();
        h.instructions.add(start);
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        if (readExtra) {
            h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
            h.instructions.add(new InsnNode(Opcodes.POP));
        }
        h.instructions.add(new JumpInsnNode(Opcodes.IFNULL, ret));
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        h.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                "org/spongepowered/asm/mixin/injection/callback/CallbackInfo", "cancel", "()V", false));
        h.instructions.add(ret);
        h.instructions.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.instructions.add(end);
        h.maxStack = 1;
        h.maxLocals = 4;
        h.localVariables = new ArrayList<LocalVariableNode>(Arrays.asList(
                new LocalVariableNode("this", "Lex/HideMixin;", null, start, end, 0),
                new LocalVariableNode("s", "Ljava/lang/String;", null, start, end, 1),
                new LocalVariableNode("extra", "Ljava/lang/Object;", null, start, end, 2),
                new LocalVariableNode("ci", "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;", null, start, end, 3)));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.visitArray("method").visit(null, SPEC);
        inject.visitArray("at").visitAnnotation(null, "Lorg/spongepowered/asm/mixin/injection/At;").visit("value", "HEAD");
        inject.visit("cancellable", Boolean.TRUE);
        h.visibleAnnotations = new ArrayList<AnnotationNode>(Collections.singletonList(inject));
        cn.methods.add(h);

        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.visitArray("value").visit(null, Type.getObjectType("pkg/Renderer"));
        cn.invisibleAnnotations = new ArrayList<AnnotationNode>(Collections.singletonList(mixin));
        return bytes(cn);
    }

    private static byte[] gameClass(String... descs) {
        ClassNode cn = new ClassNode();
        cn.version = Opcodes.V1_8;
        cn.access = Opcodes.ACC_PUBLIC;
        cn.name = "pkg/Renderer";
        cn.superName = "java/lang/Object";
        for (String d : descs) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "render", d, null, null);
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            m.maxStack = 0;
            m.maxLocals = 1 + Type.getArgumentTypes(d).length;
            cn.methods.add(m);
        }
        return bytes(cn);
    }

    private static CompatIndex indexOf(byte[] game) throws Exception {
        ClassNode cn = read(game);
        File jar = File.createTempFile("ks-game", ".jar");
        jar.deleteOnExit();
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(jar))) {
            z.putNextEntry(new ZipEntry(cn.name + ".class"));
            z.write(game);
            z.closeEntry();
        }
        return new CompatIndex("1.21.1", Collections.singletonList(jar), null);
    }

    private static void assertValid(byte[] bytes) throws Exception {
        ClassNode cn = new ClassNode();
        new ClassReader(bytes).accept(new CheckClassAdapter(cn, false), 0);
        Analyzer<BasicValue> analyzer = new Analyzer<BasicValue>(new BasicInterpreter());
        for (MethodNode mn : cn.methods) analyzer.analyze(cn.name, mn);
    }

    private static ClassNode read(byte[] bytes) {
        ClassNode cn = new ClassNode();
        new ClassReader(bytes).accept(cn, 0);
        return cn;
    }

    private static byte[] bytes(ClassNode cn) {
        ClassWriter cw = new ClassWriter(0);
        cn.accept(cw);
        return cw.toByteArray();
    }

    private static MethodNode method(ClassNode cn, String name) {
        for (MethodNode mn : cn.methods) if (mn.name.equals(name)) return mn;
        throw new AssertionError(name);
    }

    @SuppressWarnings("unchecked")
    private static String injectTarget(MethodNode mn) {
        for (AnnotationNode a : mn.visibleAnnotations) {
            if (!a.desc.endsWith("/Inject;")) continue;
            for (int i = 0; i + 1 < a.values.size(); i += 2) {
                if ("method".equals(a.values.get(i)) && a.values.get(i + 1) instanceof List) {
                    return String.valueOf(((List<Object>) a.values.get(i + 1)).get(0));
                }
            }
        }
        throw new AssertionError("no @Inject");
    }
}
