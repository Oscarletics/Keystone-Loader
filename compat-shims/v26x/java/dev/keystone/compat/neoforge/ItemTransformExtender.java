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
 * Official NeoForge 26.x constructors that vanilla records do not have: {@code ItemTransform}'s four-vector
 * constructor (right rotation) and {@code ItemTransforms}' nine-transform + {@code ImmutableMap} constructor
 * (modded {@link net.minecraft.world.item.ItemDisplayContext} entries). Extra data lives in {@link ItemTransformHooks}.
 */
public final class ItemTransformExtender implements ClassTransformer {
    private static final String TRANSFORM = "net/minecraft/client/resources/model/cuboid/ItemTransform";
    private static final String TRANSFORMS = "net/minecraft/client/resources/model/cuboid/ItemTransforms";
    private static final String HOOKS = "dev/keystone/compat/neoforge/ItemTransformHooks";
    private static final String VEC = "Lorg/joml/Vector3fc;";
    private static final String IT = "Lnet/minecraft/client/resources/model/cuboid/ItemTransform;";
    private static final String MAP = "Lcom/google/common/collect/ImmutableMap;";
    private static final String DESC3 = "(" + VEC + VEC + VEC + ")V";
    private static final String DESC4 = "(" + VEC + VEC + VEC + VEC + ")V";
    private static final String DESC9 = "(" + IT.repeat(9) + ")V";
    private static final String DESC10 = "(" + IT.repeat(9) + MAP + ")V";

    @Override
    public boolean handles(String internalName) {
        return TRANSFORM.equals(internalName) || TRANSFORMS.equals(internalName);
    }

    @Override
    public byte[] transform(String internalName, byte[] bytes) {
        if (TRANSFORM.equals(internalName)) return addCtor(bytes, TRANSFORM, DESC3, DESC4, 4, "rightRotation", "(Ljava/lang/Object;" + VEC + ")V");
        return addCtor(bytes, TRANSFORMS, DESC9, DESC10, 10, "moddedTransforms", "(Ljava/lang/Object;" + MAP + ")V");
    }

    private static byte[] addCtor(byte[] bytes, String owner, String delegate, String extra, int extraArg, String hook, String hookDesc) {
        ClassNode cn = new ClassNode();
        new ClassReader(bytes).accept(cn, 0);
        for (MethodNode m : cn.methods) {
            if ("<init>".equals(m.name) && extra.equals(m.desc)) return bytes;
        }
        MethodNode ctor = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", extra, null, null);
        InsnList c = ctor.instructions;
        c.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int n = extraArg; // last arg is the extra one; delegate uses 1..extraArg-1
        for (int i = 1; i < extraArg; i++) c.add(new VarInsnNode(Opcodes.ALOAD, i));
        c.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, owner, "<init>", delegate, false));
        c.add(new VarInsnNode(Opcodes.ALOAD, 0));
        c.add(new VarInsnNode(Opcodes.ALOAD, extraArg));
        c.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, hook, hookDesc, false));
        c.add(new InsnNode(Opcodes.RETURN));
        cn.methods.add(ctor);
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cn.accept(cw);
        return cw.toByteArray();
    }
}
