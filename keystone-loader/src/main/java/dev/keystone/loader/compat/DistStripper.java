package dev.keystone.loader.compat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.*;

/**
 * On a dedicated server, removes the methods and fields of converted mods marked client-only
 * ({@code @OnlyIn(Dist.CLIENT)} for Forge/NeoForge, {@code @Environment(EnvType.CLIENT)} for Fabric), as those loaders do,
 * so reflection over a mod class does not trip over client classes that are absent.
 */
final class DistStripper implements dev.keystone.loader.transform.ClassTransformer {
    private static final byte[][] MARKERS = { "distmarker/OnlyIn;".getBytes(StandardCharsets.US_ASCII), "fabricmc/api/Environment;".getBytes(StandardCharsets.US_ASCII) };

    @Override public boolean handles(String n) {
        return !(n.startsWith("net/minecraft/") || n.startsWith("com/mojang/") || n.startsWith("java") || n.startsWith("dev/keystone/")
            || n.startsWith("org/spongepowered/") || n.startsWith("org/objectweb/") || n.startsWith("sun/") || n.startsWith("jdk/"));
    }

    @Override public byte[] transform(String name, byte[] b) {
        if (!contains(b, MARKERS[0]) && !contains(b, MARKERS[1])) return b;
        ClassNode cn = new ClassNode();
        new ClassReader(b).accept(cn, 0);
        boolean changed = cn.methods.removeIf(m -> client(m.visibleAnnotations) || client(m.invisibleAnnotations));
        changed |= cn.fields.removeIf(f -> client(f.visibleAnnotations) || client(f.invisibleAnnotations));
        if (!changed) return b;
        ClassWriter cw = new ClassWriter(0);
        cn.accept(cw);
        return cw.toByteArray();
    }

    private static boolean client(List<AnnotationNode> anns) {
        if (anns == null) return false;
        for (AnnotationNode a : anns) {
            if (!a.desc.endsWith("distmarker/OnlyIn;") && !a.desc.endsWith("fabricmc/api/Environment;") || a.values == null) continue;
            for (int i = 0; i + 1 < a.values.size(); i += 2)
                if ("value".equals(a.values.get(i)) && a.values.get(i + 1) instanceof String[] && "CLIENT".equals(((String[]) a.values.get(i + 1))[1])) return true;
        }
        return false;
    }

    private static boolean contains(byte[] h, byte[] n) {
        outer: for (int i = 0; i <= h.length - n.length; i++) { for (int j = 0; j < n.length; j++) if (h[i + j] != n[j]) continue outer; return true; }
        return false;
    }
}
