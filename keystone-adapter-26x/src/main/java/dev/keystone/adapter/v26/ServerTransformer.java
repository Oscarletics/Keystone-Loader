package dev.keystone.adapter.v26;

import dev.keystone.loader.transform.ClassTransformer;
import org.objectweb.asm.*;

/**
 * Injects calls into {@link Hooks}. Because 26.x is unobfuscated, targets use the real
 * Minecraft names with no remapping step. (Mixin will replace this hand-written ASM.)
 */
public final class ServerTransformer implements ClassTransformer {
    private static final String DEDICATED = "net/minecraft/server/dedicated/DedicatedServer";
    private static final String SERVER = "net/minecraft/server/MinecraftServer";
    private static final String HOOKS = "dev/keystone/adapter/v26/Hooks";

    @Override public boolean handles(String n) { return n.equals(DEDICATED) || n.equals(SERVER); }

    @Override public byte[] transform(String name, byte[] bytes) {
        ClassReader cr = new ClassReader(bytes);
        ClassWriter cw = new ClassWriter(cr, 0);
        final boolean[] done = {false};
        cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
            @Override public MethodVisitor visitMethod(int access, String m, String desc, String sig, String[] ex) {
                MethodVisitor mv = super.visitMethod(access, m, desc, sig, ex);
                final String hook = name.equals(DEDICATED) && m.equals("initServer") && desc.equals("()Z") ? "onServerInit"
                        : name.equals(SERVER) && m.equals("tickServer") && desc.equals("(Ljava/util/function/BooleanSupplier;)V") ? "onServerTick" : null;
                if (hook == null) return mv;
                done[0] = true;
                return new MethodVisitor(Opcodes.ASM9, mv) {
                    @Override public void visitCode() {
                        super.visitCode();
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, hook, "(L" + SERVER + ";)V", false);
                    }
                    @Override public void visitMaxs(int stack, int locals) { super.visitMaxs(Math.max(stack, 1), locals); }
                };
            }
        }, 0);
        if (!done[0]) throw new IllegalStateException("Keystone 26.x adapter: hook target not found in " + name + "; this game version is not supported");
        return cw.toByteArray();
    }
}
