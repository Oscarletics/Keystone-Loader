package dev.keystone.loader.crash;

import dev.keystone.loader.transform.ClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Injects {@code LocalCrashReports.onGameCrashReport(this)} at the start of every
 * {@code net.minecraft.CrashReport.saveToFile} overload, so crashes the game saves (client and server,
 * 1.20.1, 1.21.1 and 26.x) produce a local Keystone report when the player opted in. The callback checks
 * the setting and never throws.
 */
public final class CrashReportTransformer implements ClassTransformer {
    static final String TARGET = "net/minecraft/CrashReport";

    @Override public boolean handles(String internalName) { return TARGET.equals(internalName); }

    @Override public byte[] transform(String internalName, byte[] bytes) {
        ClassReader cr = new ClassReader(bytes);
        ClassWriter cw = new ClassWriter(cr, ClassWriter.COMPUTE_MAXS);
        final boolean[] found = new boolean[1];
        cr.accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM9, cw) {
            @Override public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                MethodVisitor mv = super.visitMethod(access, name, desc, sig, ex);
                if (!name.equals("saveToFile") || (access & Opcodes.ACC_STATIC) != 0) return mv;
                found[0] = true;
                return new MethodVisitor(Opcodes.ASM9, mv) {
                    @Override public void visitCode() {
                        super.visitCode();
                        mv.visitVarInsn(Opcodes.ALOAD, 0);
                        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "dev/keystone/loader/crash/LocalCrashReports",
                                "onGameCrashReport", "(Ljava/lang/Object;)V", false);
                    }
                };
            }
        }, 0);
        if (!found[0]) {
            dev.keystone.loader.KeystoneLoader.log("Local crash reports: CrashReport.saveToFile not found; game crashes will only be captured if they escape the main method");
            return bytes;
        }
        return cw.toByteArray();
    }
}
