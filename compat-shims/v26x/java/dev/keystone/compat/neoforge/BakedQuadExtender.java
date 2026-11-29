package dev.keystone.compat.neoforge;

import dev.keystone.loader.transform.ClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Official NeoForge 26.x adds {@code MaterialInfo(..., boolean ambientOcclusion)}. Vanilla keeps the eight-argument
 * constructor; this emits the nine-argument one and stores the flag in {@link BakedQuadHooks}.
 */
public final class BakedQuadExtender implements ClassTransformer {
    private static final String TARGET = "net/minecraft/client/resources/model/geometry/BakedQuad$MaterialInfo";
    private static final String HOOKS = "dev/keystone/compat/neoforge/BakedQuadHooks";
    private static final String SPRITE = "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;";
    private static final String LAYER = "Lnet/minecraft/client/renderer/chunk/ChunkSectionLayer;";
    private static final String RT = "Lnet/minecraft/client/renderer/rendertype/RenderType;";
    private static final String DIR = "Lnet/minecraft/core/Direction;";
    private static final String DESC8 = "(" + SPRITE + LAYER + RT + RT + RT + "I" + DIR + "I)V";
    private static final String DESC9 = "(" + SPRITE + LAYER + RT + RT + RT + "I" + DIR + "IZ)V";

    @Override
    public boolean handles(String internalName) {
        return TARGET.equals(internalName);
    }

    @Override
    public byte[] transform(String internalName, byte[] bytes) {
        ClassNode cn = new ClassNode();
        new ClassReader(bytes).accept(cn, 0);
        for (MethodNode m : cn.methods) {
            if ("<init>".equals(m.name) && DESC9.equals(m.desc)) return bytes;
        }
        MethodNode ctor = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", DESC9, null, null);
        InsnList c = ctor.instructions;
        c.add(new VarInsnNode(Opcodes.ALOAD, 0));
        c.add(new VarInsnNode(Opcodes.ALOAD, 1));
        c.add(new VarInsnNode(Opcodes.ALOAD, 2));
        c.add(new VarInsnNode(Opcodes.ALOAD, 3));
        c.add(new VarInsnNode(Opcodes.ALOAD, 4));
        c.add(new VarInsnNode(Opcodes.ALOAD, 5));
        c.add(new VarInsnNode(Opcodes.ILOAD, 6));
        c.add(new VarInsnNode(Opcodes.ALOAD, 7));
        c.add(new VarInsnNode(Opcodes.ILOAD, 8));
        c.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, TARGET, "<init>", DESC8, false));
        c.add(new VarInsnNode(Opcodes.ALOAD, 0));
        c.add(new VarInsnNode(Opcodes.ILOAD, 9));
        c.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "ambientOcclusion", "(Ljava/lang/Object;Z)V", false));
        c.add(new InsnNode(Opcodes.RETURN));
        cn.methods.add(ctor);
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cn.accept(cw);
        return cw.toByteArray();
    }
}
