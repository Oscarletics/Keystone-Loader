package dev.keystone.python;

import dev.keystone.api.network.PacketCodec;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;

/** Packet classes and codecs for Python channels. */
public final class PyPackets {
    private PyPackets() {}
    private static final Map<String, Class<? extends PyPacket>> TYPES = new HashMap<>();
    private static final Gen GEN = new Gen(PyPackets.class.getClassLoader());

    private static final class Gen extends ClassLoader {
        Gen(ClassLoader parent) { super(parent); }
        Class<?> define(String name, byte[] b) { return defineClass(name, b, 0, b.length); }
    }

    /** @param key unique channel key (mod:name) @return its packet class */
    @SuppressWarnings("unchecked")
    public static synchronized Class<? extends PyPacket> type(String key) {
        return TYPES.computeIfAbsent(key, k -> {
            String name = "dev/keystone/python/gen/Packet" + TYPES.size() + "_" + k.replaceAll("[^A-Za-z0-9_]", "_");
            String sup = "dev/keystone/python/PyPacket";
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, name, null, sup, null);
            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(Ljava/lang/String;)V", null, null);
            mv.visitCode();
            mv.visitVarInsn(Opcodes.ALOAD, 0); mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, sup, "<init>", "(Ljava/lang/String;)V", false);
            mv.visitInsn(Opcodes.RETURN); mv.visitMaxs(0, 0); mv.visitEnd();
            cw.visitEnd();
            return (Class<? extends PyPacket>) GEN.define(name.replace('/', '.'), cw.toByteArray());
        });
    }

    /** @param type packet class @param json payload @return a packet */
    public static PyPacket create(Class<? extends PyPacket> type, String json) {
        try { return type.getConstructor(String.class).newInstance(json); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    /** @param type packet class @return codec writing the JSON as a string */
    public static PacketCodec<PyPacket> codec(Class<? extends PyPacket> type) {
        final Constructor<? extends PyPacket> c;
        try { c = type.getConstructor(String.class); } catch (NoSuchMethodException e) { throw new IllegalStateException(e); }
        return PacketCodec.of((p, buf) -> buf.writeString(p.json), buf -> {
            try { return c.newInstance(buf.readString()); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        });
    }
}
