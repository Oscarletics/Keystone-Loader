package dev.keystone.loader.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.LocalVariableAnnotationNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Rewrites a Forge/NeoForge {@code @Inject} whose target descriptor has extra trailing parameters the vanilla
 * method does not (NeoForge widens {@code BlockRenderDispatcher.renderBreakingTexture} with {@code ModelData}).
 * The handler is retargeted onto the longest vanilla overload whose argument types are a strict prefix, and the
 * unused extra parameters are dropped, only when the handler never reads those slots and its stack map is
 * {@code same} or {@code same1} (so frames do not need recomputing).
 */
final class PatchedMixinRetarget {
    private PatchedMixinRetarget() {}

    static final class Result {
        final byte[] bytes;
        final boolean refmapChanged;
        final List<String> warnings;
        Result(byte[] bytes, boolean refmapChanged, List<String> warnings) {
            this.bytes = bytes; this.refmapChanged = refmapChanged; this.warnings = warnings;
        }
    }

    /**
     * @param cls mixin class bytes
     * @param index the running game
     * @param names name translation already applied to the class (identity on 26.x and NeoForge)
     * @param refs this mixin's refmap entries, mutated when a remapped target changes; may be empty
     * @param mixinName name used in the warning (the mixin config entry)
     * @return the rewritten class, or null when nothing changed
     */
    @SuppressWarnings("unchecked")
    static Result rewrite(byte[] cls, CompatIndex index, NameMap names, Map<String, Object> refs, String mixinName) {
        if (cls == null || index == null) return null;
        ClassNode cn = new ClassNode();
        new ClassReader(cls).accept(cn, 0);
        List<String> targets = mixinTargets(cn, names);
        if (targets.isEmpty()) return null;
        Map<String, Object> map = refs == null ? Collections.<String, Object>emptyMap() : refs;
        List<String> warnings = new ArrayList<String>();
        boolean changed = false, refmapChanged = false;
        for (MethodNode mn : cn.methods) {
            List<AnnotationNode> anns = new ArrayList<AnnotationNode>();
            if (mn.visibleAnnotations != null) anns.addAll(mn.visibleAnnotations);
            if (mn.invisibleAnnotations != null) anns.addAll(mn.invisibleAnnotations);
            for (AnnotationNode a : anns) {
                if (!a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Inject;") || a.values == null) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (!"method".equals(a.values.get(i)) || !(a.values.get(i + 1) instanceof List)) continue;
                    List<Object> methods = (List<Object>) a.values.get(i + 1);
                    for (int j = 0; j < methods.size(); j++) {
                        String raw = String.valueOf(methods.get(j));
                        String resolved = map.get(raw) instanceof String ? (String) map.get(raw) : raw;
                        String applied = retargetOne(cn, mn, targets, index, resolved);
                        if (applied == null) continue;
                        if (map.get(raw) instanceof String) { map.put(raw, applied); refmapChanged = true; }
                        else methods.set(j, applied);
                        changed = true;
                        warnings.add(warning(mixinName, targets, resolved, applied));
                    }
                }
            }
        }
        if (!changed) return null;
        ClassWriter cw = new ClassWriter(0);
        cn.accept(cw);
        return new Result(cw.toByteArray(), refmapChanged, warnings);
    }

    /** @return the vanilla {@code name(desc)} written back, or null when this spec is left alone */
    private static String retargetOne(ClassNode cn, MethodNode mn, List<String> targets, CompatIndex index, String spec) {
        String[] nd = nameAndDesc(spec);
        if (nd == null) return null;
        String name = nd[0], specDesc = nd[1];
        for (String t : targets) if (index.declaresMethod(t, name + specDesc)) return null;
        String vanillaDesc = null;
        int best = -1;
        Type[] specArgs = Type.getArgumentTypes(specDesc);
        for (String t : targets) {
            for (String desc : index.methodDescriptors(t, name)) {
                Type[] args = Type.getArgumentTypes(desc);
                if (args.length >= specArgs.length) continue;
                boolean prefix = true;
                for (int i = 0; i < args.length; i++) if (!args[i].equals(specArgs[i])) { prefix = false; break; }
                if (!prefix) continue;
                if (args.length > best) { best = args.length; vanillaDesc = desc; }
                else if (args.length == best && vanillaDesc != null && !vanillaDesc.equals(desc)) return null;
            }
        }
        if (vanillaDesc == null) return null;
        if (mn.signature != null) return null;
        if (!rewriteHandler(mn, specArgs, Type.getArgumentTypes(vanillaDesc))) return null;
        return name + vanillaDesc;
    }

    /**
     * Drops the spec arguments that are not in the vanilla prefix from the handler descriptor and shifts later locals.
     * @return false when the handler does not start with the spec arguments, reads a dropped slot, or has a stack map
     * this rewrite cannot leave valid
     */
    private static boolean rewriteHandler(MethodNode mn, Type[] specArgs, Type[] vanillaArgs) {
        Type[] handler = Type.getArgumentTypes(mn.desc);
        if (handler.length < specArgs.length) return false;
        for (int i = 0; i < specArgs.length; i++) if (!handler[i].equals(specArgs[i])) return false;
        int base = (mn.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        int[] slot = new int[handler.length];
        int at = base;
        for (int i = 0; i < handler.length; i++) { slot[i] = at; at += handler[i].getSize(); }
        List<int[]> dropped = new ArrayList<int[]>();
        for (int i = vanillaArgs.length; i < specArgs.length; i++) dropped.add(new int[]{slot[i], handler[i].getSize()});
        if (dropped.isEmpty()) return false;
        for (AbstractInsnNode insn = mn.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof FrameNode) {
                int t = ((FrameNode) insn).type;
                if (t != Opcodes.F_SAME && t != Opcodes.F_SAME1) return false;
            }
            int var = varIndex(insn);
            if (var >= 0 && mapSlot(var, dropped) < 0) return false;
        }
        for (AbstractInsnNode insn = mn.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            int var = varIndex(insn);
            if (var < 0) continue;
            int mapped = mapSlot(var, dropped);
            if (insn instanceof VarInsnNode) ((VarInsnNode) insn).var = mapped;
            else ((IincInsnNode) insn).var = mapped;
        }
        if (mn.localVariables != null) {
            List<LocalVariableNode> keep = new ArrayList<LocalVariableNode>();
            for (LocalVariableNode lv : mn.localVariables) {
                int mapped = mapSlot(lv.index, dropped);
                if (mapped < 0) continue;
                lv.index = mapped;
                keep.add(lv);
            }
            mn.localVariables = keep;
        }
        shiftLocalAnnotations(mn.visibleLocalVariableAnnotations, dropped);
        shiftLocalAnnotations(mn.invisibleLocalVariableAnnotations, dropped);
        if (mn.parameters != null && mn.parameters.size() == handler.length) {
            for (int i = specArgs.length - 1; i >= vanillaArgs.length; i--) mn.parameters.remove(i);
        }
        Type[] suffix = new Type[handler.length - specArgs.length];
        System.arraycopy(handler, specArgs.length, suffix, 0, suffix.length);
        Type[] neu = new Type[vanillaArgs.length + suffix.length];
        System.arraycopy(vanillaArgs, 0, neu, 0, vanillaArgs.length);
        System.arraycopy(suffix, 0, neu, vanillaArgs.length, suffix.length);
        mn.desc = Type.getMethodDescriptor(Type.getReturnType(mn.desc), neu);
        return true;
    }

    private static void shiftLocalAnnotations(List<LocalVariableAnnotationNode> list, List<int[]> dropped) {
        if (list == null) return;
        for (LocalVariableAnnotationNode a : list) {
            if (a.index == null) continue;
            for (int i = 0; i < a.index.size(); i++) {
                int mapped = mapSlot(a.index.get(i), dropped);
                if (mapped >= 0) a.index.set(i, mapped);
            }
        }
    }

    /** @return the shifted slot, or -1 when {@code var} is one of the dropped parameter slots */
    private static int mapSlot(int var, List<int[]> dropped) {
        int sub = 0;
        for (int[] d : dropped) {
            if (var == d[0]) return -1;
            if (d[0] < var) sub += d[1];
        }
        return var - sub;
    }

    private static int varIndex(AbstractInsnNode insn) {
        if (insn instanceof VarInsnNode) return ((VarInsnNode) insn).var;
        if (insn instanceof IincInsnNode) return ((IincInsnNode) insn).var;
        return -1;
    }

    private static String[] nameAndDesc(String spec) {
        String n = spec == null ? "" : spec.trim();
        if (n.startsWith("L") && n.contains(";")) n = n.substring(n.indexOf(';') + 1);
        int p = n.indexOf('(');
        int e = n.indexOf(')');
        if (p <= 0 || e < p) return null;
        String name = n.substring(0, p);
        if (name.isEmpty() || name.indexOf('*') >= 0 || name.indexOf('/') >= 0 || name.charAt(0) == '<') return null;
        if (name.startsWith("lambda$")) return null;
        return new String[]{name, n.substring(p)};
    }

    private static List<String> mixinTargets(ClassNode cn, NameMap names) {
        List<String> targets = new ArrayList<String>();
        List<AnnotationNode> anns = new ArrayList<AnnotationNode>();
        if (cn.visibleAnnotations != null) anns.addAll(cn.visibleAnnotations);
        if (cn.invisibleAnnotations != null) anns.addAll(cn.invisibleAnnotations);
        for (AnnotationNode a : anns) {
            if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || a.values == null) continue;
            for (int i = 0; i + 1 < a.values.size(); i += 2) {
                if (!(a.values.get(i + 1) instanceof List)) continue;
                for (Object v : (List<?>) a.values.get(i + 1)) {
                    if (v instanceof Type) targets.add(((Type) v).getInternalName());
                    else if (v instanceof String) targets.add(names.mapClass(((String) v).replace('.', '/')));
                }
            }
        }
        return targets;
    }

    private static String warning(String mixinName, List<String> targets, String spec, String applied) {
        String[] from = nameAndDesc(spec);
        String[] to = nameAndDesc(applied);
        String owner = targets.get(0);
        int slash = owner.lastIndexOf('/');
        String simple = slash < 0 ? owner : owner.substring(slash + 1);
        StringBuilder dropped = new StringBuilder();
        if (from != null && to != null) {
            Type[] a = Type.getArgumentTypes(from[1]);
            Type[] b = Type.getArgumentTypes(to[1]);
            for (int i = b.length; i < a.length; i++) {
                if (dropped.length() > 0) dropped.append(", ");
                dropped.append(a[i].getClassName());
            }
        }
        String method = to == null ? applied : to[0];
        return "Mixin " + mixinName + " retargeted onto " + simple + "." + method
                + " (dropped NeoForge-only parameter " + dropped + "), so it applies to the vanilla method";
    }
}
