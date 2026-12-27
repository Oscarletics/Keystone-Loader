package dev.keystone.adapter.v26;

import dev.keystone.loader.transform.ClassTransformer;
import dev.keystone.loader.transform.KeystoneClassLoader;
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
    static final String COMMAND_BOX = "net/minecraft/commands/CommandBox";
    static final String PARSE_CONTEXT = "net/minecraft/commands/ParseContext";
    static final String COMMAND_SOURCE = "net/minecraft/commands/CommandSourceStack";
    static final String SUGGESTION_PROVIDER = "net/minecraft/commands/SharedSuggestionProvider";
    static final String BLOCK_ITEM = "net/minecraft/world/item/BlockItem";
    private static final String LEGACY_REQ = "dev/keystone/compat/LegacyRequirement";
    private static final String HOOKS = "dev/keystone/adapter/v26/Hooks";
    private static final String CLIENT_HOOKS = "dev/keystone/adapter/v26/ClientHooks";

    @Override public boolean handles(String n) {
        return n.equals(DEDICATED) || n.equals(SERVER) || n.equals(REGISTRIES) || n.equals(REGISTRIES_BUILDER) || n.equals(COMMANDS) || n.equals(GAME_MODE)
                || n.equals(PACK_REPO) || n.equals(MINECRAFT) || n.equals(COMMAND_BOX) || n.equals(PARSE_CONTEXT)
                || n.equals(COMMAND_SOURCE) || n.equals(BLOCK_ITEM) || argumentBridge(n);
    }

    @Override public byte[] transform(String name, byte[] bytes) {
        ClassReader cr = new ClassReader(bytes);
        ClassWriter cw = new ClassWriter(cr, 0);
        Set<String> done = new HashSet<>();
        Set<String> seen = new HashSet<>();
        cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
            @Override public void visit(int version, int access, String n, String sig, String superName, String[] ifaces) {
                if (name.equals(BLOCK_ITEM) || argumentBridge(name)) done.add(name);
                if (name.equals(COMMAND_SOURCE)) {
                    done.add(name);
                    boolean has = false;
                    if (ifaces != null) for (String i : ifaces) if (SUGGESTION_PROVIDER.equals(i)) has = true;
                    // 26.4 dropped this interface. Chunky's permission fallback still names it in a
                    // method descriptor, so the class has to implement it or the check cannot link.
                    if (!has) {
                        defineSuggestionProvider();
                        String[] next = new String[(ifaces == null ? 0 : ifaces.length) + 1];
                        if (ifaces != null) System.arraycopy(ifaces, 0, next, 0, ifaces.length);
                        next[next.length - 1] = SUGGESTION_PROVIDER;
                        ifaces = next;
                    }
                }
                super.visit(version, access, n, sig, superName, ifaces);
            }
            @Override public MethodVisitor visitMethod(int access, String m, String desc, String sig, String[] ex) {
                if (argumentBridge(name)) seen.add(m + desc);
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
                    case COMMAND_BOX + ".canNodeRun(Lcom/mojang/brigadier/tree/CommandNode;Lnet/minecraft/server/permissions/PermissionSetSupplier;)Z":
                        done.add(target); return canNodeRun(mv);
                    case COMMAND_BOX + ".convertNodePermissionCheck(Ljava/util/function/Predicate;)Ljava/util/function/Predicate;":
                        done.add(target); return keepLegacyRequirement(mv);
                    case BLOCK_ITEM + ".place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;":
                        // 26.4/26.4.1 only. 26.1–26.3 keep getPlaceSound(BlockState), which the mixin redirects.
                        return placeSound264(mv);
                    default:
                        if (name.equals(COMMANDS) && m.equals("registerVanillaCommands") && desc.startsWith("(Lcom/mojang/brigadier/CommandDispatcher;")) { done.add(COMMANDS); return beforeReturn(mv, HOOKS, "onCommandDispatcher", "(Lcom/mojang/brigadier/CommandDispatcher;)V"); }
                        if (name.equals(COMMANDS) && m.equals("<init>") && !desc.equals("(Ljava/util/function/Consumer;)V")) { done.add(COMMANDS); return beforeReturn(mv, HOOKS, "onCommands", "(L" + COMMANDS + ";)V"); }
                        if (name.equals(PARSE_CONTEXT) && m.equals("of") && desc.equals("(Lnet/minecraft/commands/CommandSourceStack;)Lnet/minecraft/commands/ParseContext;")) { done.add(target); return rememberSource(mv, false); }
                        if (name.equals(PARSE_CONTEXT) && m.equals("of") && desc.equals("(Lnet/minecraft/server/level/ServerPlayer;)Lnet/minecraft/commands/ParseContext;")) { done.add(target); return rememberSource(mv, true); }
                        return mv;
                }
            }
            @Override public void visitEnd() {
                if (argumentBridge(name)) addArgumentBridges(this, name, seen);
                super.visitEnd();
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

    /** Empty stand-in for the interface 26.4 removed. Skipped when a jar already has the real class. */
    private static void defineSuggestionProvider() {
        ClassLoader loader = ServerTransformer.class.getClassLoader();
        if (!(loader instanceof KeystoneClassLoader game)) return;
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE,
                SUGGESTION_PROVIDER, null, "java/lang/Object", null);
        cw.visitEnd();
        game.defineGenerated(SUGGESTION_PROVIDER, cw.toByteArray());
    }

    /** Return a {@link dev.keystone.compat.LegacyRequirement} unchanged so the node keeps the mod predicate. */
    private static MethodVisitor keepLegacyRequirement(MethodVisitor mv) {
        return new MethodVisitor(Opcodes.ASM9, mv) {
            @Override public void visitCode() {
                super.visitCode();
                Label go = new Label();
                super.visitVarInsn(Opcodes.ALOAD, 0);
                super.visitTypeInsn(Opcodes.INSTANCEOF, LEGACY_REQ);
                super.visitJumpInsn(Opcodes.IFEQ, go);
                super.visitVarInsn(Opcodes.ALOAD, 0);
                super.visitInsn(Opcodes.ARETURN);
                super.visitLabel(go);
                super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            }
            @Override public void visitMaxs(int s, int l) { super.visitMaxs(Math.max(s, 1), l); }
        };
    }

    /** Before {@code ParseContext.of} returns, remember which source the context was built from. */
    private static MethodVisitor rememberSource(MethodVisitor mv, boolean player) {
        return new MethodVisitor(Opcodes.ASM9, mv) {
            @Override public void visitInsn(int op) {
                if (op == Opcodes.ARETURN) {
                    super.visitInsn(Opcodes.DUP);
                    super.visitVarInsn(Opcodes.ALOAD, 0);
                    if (player) super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/server/level/ServerPlayer",
                            "createCommandSourceStack", "()Lnet/minecraft/commands/CommandSourceStack;", false);
                    super.visitMethodInsn(Opcodes.INVOKESTATIC, LEGACY_REQ, "remember", "(Ljava/lang/Object;Ljava/lang/Object;)V", false);
                }
                super.visitInsn(op);
            }
            @Override public void visitMaxs(int s, int l) { super.visitMaxs(s + 2, l); }
        };
    }

    /**
     * Same as vanilla {@code canNodeRun}, plus a legacy predicate tested against the supplier.
     * The whole body is replaced: inserting a branch into the middle of the existing frames is unsafe
     * with {@code ClassWriter} flag 0.
     */
    private static MethodVisitor canNodeRun(MethodVisitor delegate) {
        return new MethodVisitor(Opcodes.ASM9, null) {
            @Override public void visitCode() {
                delegate.visitCode();
                Label notRoot = new Label();
                Label notLegacy = new Label();
                Label bad = new Label();
                delegate.visitVarInsn(Opcodes.ALOAD, 0);
                delegate.visitTypeInsn(Opcodes.INSTANCEOF, "com/mojang/brigadier/tree/RootCommandNode");
                delegate.visitJumpInsn(Opcodes.IFEQ, notRoot);
                delegate.visitInsn(Opcodes.ICONST_1);
                delegate.visitInsn(Opcodes.IRETURN);
                delegate.visitLabel(notRoot);
                delegate.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                delegate.visitVarInsn(Opcodes.ALOAD, 0);
                delegate.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "com/mojang/brigadier/tree/CommandNode", "getRequirement", "()Ljava/util/function/Predicate;", false);
                delegate.visitVarInsn(Opcodes.ASTORE, 2);
                delegate.visitVarInsn(Opcodes.ALOAD, 2);
                delegate.visitTypeInsn(Opcodes.INSTANCEOF, LEGACY_REQ);
                delegate.visitJumpInsn(Opcodes.IFEQ, notLegacy);
                delegate.visitVarInsn(Opcodes.ALOAD, 2);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", "test", "(Ljava/lang/Object;)Z", true);
                delegate.visitInsn(Opcodes.IRETURN);
                delegate.visitLabel(notLegacy);
                delegate.visitFrame(Opcodes.F_APPEND, 1, new Object[]{"java/util/function/Predicate"}, 0, null);
                delegate.visitVarInsn(Opcodes.ALOAD, 2);
                delegate.visitTypeInsn(Opcodes.INSTANCEOF, "net/minecraft/server/permissions/PermissionProviderCheck");
                delegate.visitJumpInsn(Opcodes.IFEQ, bad);
                delegate.visitVarInsn(Opcodes.ALOAD, 2);
                delegate.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/server/permissions/PermissionProviderCheck");
                delegate.visitVarInsn(Opcodes.ASTORE, 3);
                delegate.visitVarInsn(Opcodes.ALOAD, 3);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/server/permissions/PermissionProviderCheck", "test",
                        "(Lnet/minecraft/server/permissions/PermissionSetSupplier;)Z", false);
                delegate.visitInsn(Opcodes.IRETURN);
                delegate.visitLabel(bad);
                delegate.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                delegate.visitTypeInsn(Opcodes.NEW, "java/lang/UnsupportedOperationException");
                delegate.visitInsn(Opcodes.DUP);
                delegate.visitLdcInsn("Keystone: unsupported command requirement ");
                delegate.visitVarInsn(Opcodes.ALOAD, 2);
                delegate.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/String", "valueOf", "(Ljava/lang/Object;)Ljava/lang/String;", false);
                delegate.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "concat", "(Ljava/lang/String;)Ljava/lang/String;", false);
                delegate.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/UnsupportedOperationException", "<init>", "(Ljava/lang/String;)V", false);
                delegate.visitInsn(Opcodes.ATHROW);
            }
            @Override public void visitMaxs(int s, int l) { delegate.visitMaxs(Math.max(s, 4), Math.max(l, 4)); }
            @Override public void visitEnd() { delegate.visitEnd(); }
        };
    }

    /**
     * 26.4 {@code BlockItem.place} calls {@code getPlaceSound(BlockSoundSet)} and plays the holder.
     * Locals at that call, on both 26.4 and 26.4.1: 4 = pos, 5 = level, 6 = player, 8 = placed state,
     * and the sound set is already on the stack. The helper returns a {@code Holder}, so the following
     * {@code astore} and the existing frames stay valid. 26.1–26.3 have no such invoke.
     */
    private static MethodVisitor placeSound264(MethodVisitor mv) {
        final String desc = "(Lnet/minecraft/world/level/block/sounds/BlockSoundSet;)Lnet/minecraft/core/Holder;";
        return new MethodVisitor(Opcodes.ASM9, mv) {
            @Override public void visitMethodInsn(int opcode, String owner, String name, String d, boolean itf) {
                if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals(BLOCK_ITEM) && name.equals("getPlaceSound") && d.equals(desc)) {
                    super.visitVarInsn(Opcodes.ALOAD, 8);
                    super.visitVarInsn(Opcodes.ALOAD, 5);
                    super.visitVarInsn(Opcodes.ALOAD, 4);
                    super.visitVarInsn(Opcodes.ALOAD, 6);
                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "dev/keystone/compat/neoforge/BlockSounds", "placeSoundHolder",
                            "(Ljava/lang/Object;Ljava/lang/Object;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/core/Holder;",
                            false);
                    return;
                }
                super.visitMethodInsn(opcode, owner, name, d, itf);
            }
            @Override public void visitMaxs(int s, int l) { super.visitMaxs(Math.max(s, 8), l); }
        };
    }

    /**
     * 26.4 factory methods return {@code ArgumentType} instead of the concrete class, so a mod built
     * against 26.3 cannot link {@code blockPos()LBlockPosArgument;}. Add the old descriptor when it
     * is missing. {@code ArgumentTypes26.wrap} turns the returned object into the snapshot wrapper.
     * {@code dimension()} and {@code player()} are added by their mixin classes instead.
     */
    static boolean argumentBridge(String internal) {
        return internal.equals("net/minecraft/commands/arguments/coordinates/BlockPosArgument")
                || internal.equals("net/minecraft/commands/arguments/coordinates/ColumnPosArgument")
                || internal.equals("net/minecraft/commands/arguments/coordinates/RotationArgument")
                || internal.equals("net/minecraft/commands/arguments/coordinates/Vec3Argument")
                || internal.equals("net/minecraft/commands/arguments/coordinates/Vec2Argument")
                || internal.equals("net/minecraft/commands/arguments/IdentifierArgument")
                || internal.equals("net/minecraft/commands/arguments/item/ItemArgument")
                || internal.equals("net/minecraft/commands/arguments/blocks/BlockStateArgument")
                || internal.equals("net/minecraft/commands/arguments/GameProfileArgument")
                || internal.equals("net/minecraft/commands/arguments/MessageArgument")
                || internal.equals("net/minecraft/commands/arguments/EntityArgument");
    }

    private static void addArgumentBridges(ClassVisitor cv, String owner, Set<String> seen) {
        String self = "()L" + owner + ";";
        switch (owner) {
            case "net/minecraft/commands/arguments/coordinates/BlockPosArgument" -> instanceBridge(cv, owner, seen, "blockPos", self);
            case "net/minecraft/commands/arguments/coordinates/ColumnPosArgument" -> instanceBridge(cv, owner, seen, "columnPos", self);
            case "net/minecraft/commands/arguments/coordinates/RotationArgument" -> instanceBridge(cv, owner, seen, "rotation", self);
            case "net/minecraft/commands/arguments/IdentifierArgument" -> instanceBridge(cv, owner, seen, "id", self);
            case "net/minecraft/commands/arguments/GameProfileArgument" -> instanceBridge(cv, owner, seen, "gameProfile", self);
            case "net/minecraft/commands/arguments/MessageArgument" -> instanceBridge(cv, owner, seen, "message", self);
            case "net/minecraft/commands/arguments/item/ItemArgument" -> instanceBridge(cv, owner, seen, "item",
                    "(Lnet/minecraft/commands/CommandBuildContext;)L" + owner + ";");
            case "net/minecraft/commands/arguments/blocks/BlockStateArgument" -> instanceBridge(cv, owner, seen, "block",
                    "(Lnet/minecraft/commands/CommandBuildContext;)L" + owner + ";");
            case "net/minecraft/commands/arguments/coordinates/Vec3Argument",
                 "net/minecraft/commands/arguments/coordinates/Vec2Argument" -> {
                boolCtor(cv, owner, seen, owner.endsWith("Vec3Argument") ? "vec3" : "vec2", self, true);
                boolCtorArg(cv, owner, seen, owner.endsWith("Vec3Argument") ? "vec3" : "vec2", "(Z)L" + owner + ";");
            }
            case "net/minecraft/commands/arguments/EntityArgument" -> {
                entityCtor(cv, owner, seen, "entity", self, true, false);
                entityCtor(cv, owner, seen, "entities", self, false, false);
                entityCtor(cv, owner, seen, "players", self, false, true);
            }
            default -> { }
        }
    }

    private static void instanceBridge(ClassVisitor cv, String owner, Set<String> seen, String method, String desc) {
        if (seen.contains(method + desc)) return;
        MethodVisitor mv = cv.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, method, desc, null, null);
        mv.visitCode();
        mv.visitFieldInsn(Opcodes.GETSTATIC, owner, "INSTANCE", "L" + owner + ";");
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(1, Math.max(1, (org.objectweb.asm.Type.getArgumentTypes(desc).length)));
        mv.visitEnd();
    }

    private static void boolCtor(ClassVisitor cv, String owner, Set<String> seen, String method, String desc, boolean centerCorrect) {
        if (seen.contains(method + desc)) return;
        MethodVisitor mv = cv.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, method, desc, null, null);
        mv.visitCode();
        mv.visitTypeInsn(Opcodes.NEW, owner);
        mv.visitInsn(Opcodes.DUP);
        mv.visitInsn(centerCorrect ? Opcodes.ICONST_1 : Opcodes.ICONST_0);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, "<init>", "(Z)V", false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(3, 0);
        mv.visitEnd();
    }

    private static void boolCtorArg(ClassVisitor cv, String owner, Set<String> seen, String method, String desc) {
        if (seen.contains(method + desc)) return;
        MethodVisitor mv = cv.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, method, desc, null, null);
        mv.visitCode();
        mv.visitTypeInsn(Opcodes.NEW, owner);
        mv.visitInsn(Opcodes.DUP);
        mv.visitVarInsn(Opcodes.ILOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, "<init>", "(Z)V", false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(3, 1);
        mv.visitEnd();
    }

    private static void entityCtor(ClassVisitor cv, String owner, Set<String> seen, String method, String desc, boolean single, boolean players) {
        if (seen.contains(method + desc)) return;
        MethodVisitor mv = cv.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, method, desc, null, null);
        mv.visitCode();
        mv.visitTypeInsn(Opcodes.NEW, owner);
        mv.visitInsn(Opcodes.DUP);
        mv.visitInsn(single ? Opcodes.ICONST_1 : Opcodes.ICONST_0);
        mv.visitInsn(players ? Opcodes.ICONST_1 : Opcodes.ICONST_0);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, "<init>", "(ZZ)V", false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(4, 0);
        mv.visitEnd();
    }
}
