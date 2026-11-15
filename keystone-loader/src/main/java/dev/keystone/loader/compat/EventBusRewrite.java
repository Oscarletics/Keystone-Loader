package dev.keystone.loader.compat;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Forge and NeoForge infer a listener's event type from the lambda's generic signature at runtime (TypeTools). Keystone
 * can't do that portably, so the converter does it once: when {@code bus.addListener(lambda)} gets its Consumer straight
 * from a lambda or method reference, the event class is read from the lambda's instantiated type and passed to
 * {@code keystone$addListener(..., Class)}, which the compatibility layer's IEventBus implements.
 */
final class EventBusRewrite {
    private EventBusRewrite() {}

    private static final Set<String> SERIALIZABLE_TARGETS = new HashSet<>(Arrays.asList(
            "java/util/function/Consumer", "java/util/function/BiConsumer", "java/util/function/Function", "java/util/function/Supplier"));

    /**
     * Libraries such as GlitchCore resolve a listener's event type at runtime with typetools'
     * {@code TypeResolver.resolveRawArgument(Consumer.class, listener.getClass())}. A lambda's class file can't be read
     * on modern Java, so the converter creates these lambdas as serializable (LambdaMetafactory.altMetafactory with
     * FLAG_SERIALIZABLE, which is how javac compiles a serializable lambda): Keystone's TypeResolver then reads the
     * instantiated type from the lambda's {@code writeReplace}. Behaviour and identity of the lambda are unchanged.
     */
    static void serializableLambdas(ClassNode cn) {
        for (MethodNode mn : cn.methods) {
            if (mn.instructions == null) continue;
            for (AbstractInsnNode in : mn.instructions.toArray()) {
                if (!(in instanceof InvokeDynamicInsnNode)) continue;
                InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) in;
                if (!indy.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory") || !indy.bsm.getName().equals("metafactory") || indy.bsmArgs.length != 3) continue;
                Type ret = Type.getReturnType(indy.desc);
                if (ret.getSort() != Type.OBJECT || !SERIALIZABLE_TARGETS.contains(ret.getInternalName())) continue;
                indy.bsm = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "altMetafactory",
                        "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite;", false);
                indy.bsmArgs = new Object[] { indy.bsmArgs[0], indy.bsmArgs[1], indy.bsmArgs[2], 1 /* FLAG_SERIALIZABLE */ };
            }
        }
    }

    static void apply(ClassNode cn) {
        for (MethodNode mn : cn.methods) {
            if (mn.instructions == null) continue;
            for (AbstractInsnNode in : mn.instructions.toArray()) {
                if (!(in instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) in;
                if (!call.name.equals("addListener") || !call.owner.endsWith("/IEventBus") || !call.desc.endsWith("Ljava/util/function/Consumer;)V")) continue;
                AbstractInsnNode prev = call.getPrevious();
                while (prev != null && (prev.getOpcode() < 0)) prev = prev.getPrevious(); // labels, line numbers
                if (!(prev instanceof InvokeDynamicInsnNode)) continue;
                InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) prev;
                if (indy.bsmArgs.length < 3 || !(indy.bsmArgs[2] instanceof Type) || !(indy.bsmArgs[1] instanceof Handle)) continue;
                Type[] args = ((Type) indy.bsmArgs[2]).getArgumentTypes();
                if (args.length != 1 || args[0].getSort() != Type.OBJECT) continue;
                mn.instructions.insertBefore(call, new LdcInsnNode(args[0]));
                String desc = call.desc.replace("Ljava/util/function/Consumer;)V", "Ljava/util/function/Consumer;Ljava/lang/Class;)V");
                mn.instructions.set(call, new MethodInsnNode(call.getOpcode(), call.owner, "keystone$addListener", desc, call.itf));
                mn.maxStack += 1;
            }
        }
    }
}
