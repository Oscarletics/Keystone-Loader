package dev.keystone.adapter.v26;

import dev.keystone.loader.transform.ClassTransformer;
import org.objectweb.asm.*;

import java.util.HashSet;
import java.util.Set;

/**
 * Injects calls into {@link Hooks}. Because 26.x is unobfuscated, targets use the real
 * Minecraft names with no remapping step. (Mixin will replace this hand-written ASM.)
 */
public final class ServerTransformer implements ClassTransformer {
    static final String DEDICATED = "net/minecraft/server/dedicated/DedicatedServer";
    static final String SERVER = "net/minecraft/server/MinecraftServer";
    static final String REGISTRIES = "net/minecraft/core/registries/BuiltInRegistries";
    static final String REGISTRIES_BUILDER = "net/minecraft/core/registries/BuiltinRegistryBuilder";
    static final String COMMANDS = "net/minecraft/commands/Commands";
    static final String GAME_MODE = "net/minecraft/server/level/ServerPlayerGameMode";
    static final String PACK_REPO = "net/minecraft/server/packs/repository/PackRepository";
    static final String MINECRAFT = "net/minecraft/client/Minecraft";
    private static final String HOOKS = "dev/keystone/adapter/v26/Hooks";
    private static final String CLIENT_HOOKS = "dev/keystone/adapter/v26/ClientHooks";

    @Override public boolean handles(String n) {
        return n.equals(DEDICATED) || n.equals(SERVER) || n.equals(REGISTRIES) || n.equals(REGISTRIES_BUILDER) || n.equals(COMMANDS) || n.equals(GAME_MODE)
                || n.equals(PACK_REPO) || n.equals(MINECRAFT);
    }

    @Override public byte[] transform(String name, byte[] bytes) {
        ClassReader cr = new ClassReader(bytes);
        ClassWriter cw = new ClassWriter(cr, 0);
        Set<String> done = new HashSet<>();
        cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
            @Override public MethodVisitor visitMethod(int access, String m, String desc, String sig, String[] ex) {
                MethodVisitor mv = super.visitMethod(access, m, desc, sig, ex);
                String target = name + "." + m + desc;
                switch (target) {
                    case DEDICATED + ".initServer()Z":
                        done.add(target); return head(mv, Opcodes.ALOAD, 0, HOOKS, "onServerInit", "(L" + SERVER + ";)V");
                    case SERVER + ".tickServer(Ljava/util/function/BooleanSupplier;)V":
                        done.add(target); return head(mv, Opcodes.ALOAD, 0, HOOKS, "onServerTick", "(L" + SERVER + ";)V");
                    case REGISTRIES + ".freeze()V":
                    case REGISTRIES_BUILDER + ".freeze()V":
                        done.add(target); return head(mv, -1, 0, HOOKS, "beforeRegistryFreeze", "()V");
                    case REGISTRIES + ".bootStrap()V":
                        // 26.4 moved freeze() to BuiltinRegistryBuilder; BuiltInRegistries still has bootStrap().
                        done.add(target); return mv;
                    case GAME_MODE + ".destroyBlock(Lnet/minecraft/core/BlockPos;)Z":
                        done.add(target); return blockBreak(mv);
                    case PACK_REPO + ".<init>([Lnet/minecraft/server/packs/repository/RepositorySource;)V":
                        done.add(target); return packSources(mv);
                    case MINECRAFT + ".<init>(Lnet/minecraft/client/main/GameConfig;)V":
                        done.add(target); return beforeReturn(mv, CLIENT_HOOKS, "onClientInit", "(L" + MINECRAFT + ";)V");
                    case MINECRAFT + ".tick()V":
                        done.add(target); return head(mv, Opcodes.ALOAD, 0, CLIENT_HOOKS, "onClientTick", "(L" + MINECRAFT + ";)V");
                    default:
                        if (name.equals(COMMANDS) && m.equals("registerVanillaCommands") && desc.startsWith("(Lcom/mojang/brigadier/CommandDispatcher;")) { done.add(COMMANDS); return beforeReturn(mv, HOOKS, "onCommandDispatcher", "(Lcom/mojang/brigadier/CommandDispatcher;)V"); }
                        if (name.equals(COMMANDS) && m.equals("<init>") && !desc.equals("(Ljava/util/function/Consumer;)V")) { done.add(COMMANDS); return beforeReturn(mv, HOOKS, "onCommands", "(L" + COMMANDS + ";)V"); }
                        return mv;
                }
            }
        }, 0);
        if (done.isEmpty()) throw new IllegalStateException("Keystone 26.x adapter: hook target not found in " + name + "; this game version is not supported");
        return cw.toByteArray();
    }

    private static MethodVisitor head(MethodVisitor mv, int loadOp, int var, String owner, String hook, String hookDesc) {
        return new MethodVisitor(Opcodes.ASM9, mv) {
            @Override public void visitCode() {
                super.visitCode();
                if (loadOp >= 0) super.visitVarInsn(loadOp, var);
                super.visitMethodInsn(Opcodes.INVOKESTATIC, owner, hook, hookDesc, false);
            }
            @Override public void visitMaxs(int s, int l) { super.visitMaxs(Math.max(s, 1), l); }
        };
    }

    /** {@code sources = ModPacks.withKeystone(sources);} at the head of the constructor. */
    private static MethodVisitor packSources(MethodVisitor mv) {
        return new MethodVisitor(Opcodes.ASM9, mv) {
            @Override public void visitCode() {
                super.visitCode();
                super.visitVarInsn(Opcodes.ALOAD, 1);
                super.visitMethodInsn(Opcodes.INVOKESTATIC, "dev/keystone/adapter/v26/ModPacks", "withKeystone",
                        "([Lnet/minecraft/server/packs/repository/RepositorySource;)[Lnet/minecraft/server/packs/repository/RepositorySource;", false);
                super.visitVarInsn(Opcodes.ASTORE, 1);
            }
            @Override public void visitMaxs(int s, int l) { super.visitMaxs(Math.max(s, 1), l); }
        };
    }

    private static MethodVisitor beforeReturn(MethodVisitor mv, String owner, String hook, String hookDesc) {
        return new MethodVisitor(Opcodes.ASM9, mv) {
            @Override public void visitInsn(int op) {
                if (op == Opcodes.RETURN) {
                    super.visitVarInsn(Opcodes.ALOAD, 0);
                    super.visitMethodInsn(Opcodes.INVOKESTATIC, owner, hook, hookDesc, false);
                }
                super.visitInsn(op);
            }
            @Override public void visitMaxs(int s, int l) { super.visitMaxs(Math.max(s, 1), l); }
        };
    }

    /** {@code if (Hooks.onBlockBreak(this.player, this.level, pos)) return false;} */
    private static MethodVisitor blockBreak(MethodVisitor mv) {
        return new MethodVisitor(Opcodes.ASM9, mv) {
            @Override public void visitCode() {
                super.visitCode();
                Label go = new Label();
                super.visitVarInsn(Opcodes.ALOAD, 0);
                super.visitFieldInsn(Opcodes.GETFIELD, GAME_MODE, "player", "Lnet/minecraft/server/level/ServerPlayer;");
                super.visitVarInsn(Opcodes.ALOAD, 0);
                super.visitFieldInsn(Opcodes.GETFIELD, GAME_MODE, "level", "Lnet/minecraft/server/level/ServerLevel;");
                super.visitVarInsn(Opcodes.ALOAD, 1);
                super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onBlockBreak",
                        "(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Z", false);
                super.visitJumpInsn(Opcodes.IFEQ, go);
                super.visitInsn(Opcodes.ICONST_0);
                super.visitInsn(Opcodes.IRETURN);
                super.visitLabel(go);
                super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            }
            @Override public void visitMaxs(int s, int l) { super.visitMaxs(Math.max(s, 3), l); }
        };
    }
}
