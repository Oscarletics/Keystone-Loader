package dev.keystone.loader.compat;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

/**
 * Forge and NeoForge infer a listener's event type from the lambda's generic signature at runtime (TypeTools). Keystone
 * can't do that portably, so the converter does it once: when {@code bus.addListener(lambda)} gets its Consumer straight
 * from a lambda or method reference, the event class is read from the lambda's instantiated type and passed to
 * {@code keystone$addListener(..., Class)}, which the compatibility layer's IEventBus implements.
 */
final class EventBusRewrite {
    private EventBusRewrite() {}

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
