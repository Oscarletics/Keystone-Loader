package dev.keystone.compat.neoforge;

import dev.keystone.loader.compat.MiniJson;
import dev.keystone.loader.transform.ClassTransformer;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

/**
 * Generic NeoForge {@code enumextensions.json} support, modelled on FML 1.21.1 RuntimeEnumExtender: entries are
 * added to the enum while its class is defined (static initializer + {@code $values()}), never by reflective
 * mutation afterwards. Same input and the same deterministic order (owning mod id, then field name) on client and
 * dedicated server, so networked enums such as RecipeBookType get identical ordinals on both sides.
 *
 * <p>Supported targets: enums implementing the shim IExtensibleEnum, plus the vanilla enums NeoForge makes
 * extensible that Keystone backs ({@link #VANILLA}): {@code RecipeBookType}, {@code RecipeBookCategories},
 * {@code HumanoidModel.ArmPose}, and {@code ItemDisplayContext}. Anything else (unknown vanilla enum, ECJ-compiled
 * enum without {@code $values}, @IndexedEnum/@NamedEnum on a target Keystone does not back, missing or reserved
 * constructor, bad parameter, duplicate or unprefixed name) is rejected per entry with a logged reason and a compat
 * failure for the owning mod; the class is otherwise left untouched, so a rejected entry fails at the mod's own
 * lookup, not inside class loading.
 */
public final class EnumExtender implements ClassTransformer {
    private static final String PROXY = "net/neoforged/fml/common/asm/enumextension/EnumProxy";
    private static final String EXTENSIBLE = "net/neoforged/fml/common/asm/enumextension/IExtensibleEnum";
    private static final String HOOKS = "dev/keystone/compat/neoforge/EnumHooks";

    /** A NeoForge-patched vanilla enum: which constructors mods may use, and how the NeoForge-added ones are built. */
    record Vanilla(Set<String> reserved, List<Bridge> bridges) {}
    /** A constructor NeoForge adds; Keystone emits it as: delegate to a vanilla constructor, then call a hook. */
    record Bridge(String desc, String delegateDesc, int kind) {}
    static final int ICONS = 0, ARM_POSE = 1, DISPLAY_CONTEXT = 2;

    static final Map<String, Vanilla> VANILLA = Map.of(
            "net/minecraft/world/inventory/RecipeBookType", new Vanilla(Set.of(), List.of()),
            "net/minecraft/client/RecipeBookCategories", new Vanilla(
                    Set.of("(Ljava/lang/String;I[Lnet/minecraft/world/item/ItemStack;)V"),
                    List.of(new Bridge("(Ljava/lang/String;ILjava/util/function/Supplier;)V", "(Ljava/lang/String;I[Lnet/minecraft/world/item/ItemStack;)V", ICONS))),
            "net/minecraft/client/model/HumanoidModel$ArmPose", new Vanilla(
                    Set.of("(Ljava/lang/String;IZ)V"),
                    List.of(new Bridge("(Ljava/lang/String;IZLnet/neoforged/neoforge/client/IArmPoseTransformer;)V", "(Ljava/lang/String;IZ)V", ARM_POSE))),
            // Official constructor is (int id, String name, String fallbackName); id -1 becomes the generated ordinal.
            "net/minecraft/world/item/ItemDisplayContext", new Vanilla(
                    Set.of("(Ljava/lang/String;IILjava/lang/String;)V"),
                    List.of(new Bridge("(Ljava/lang/String;IILjava/lang/String;Ljava/lang/String;)V", "(Ljava/lang/String;IILjava/lang/String;)V", DISPLAY_CONTEXT))));

    record Proto(String mod, String enumName, String field, String ctorDesc, Object params, String source) {}

    private static volatile Map<String, List<Proto>> protos;
    private static final ThreadLocal<Boolean> LOADING = new ThreadLocal<>();
    /** Results for probes/tests: enum -> added field names, and rejected entries with reasons. */
    public static final Map<String, List<String>> APPLIED = Collections.synchronizedMap(new LinkedHashMap<>());
    public static final List<String> REJECTED = Collections.synchronizedList(new ArrayList<>());

    @Override
    public boolean handles(String internalName) {
        Map<String, List<Proto>> p = protos();
        return p.containsKey(internalName);
    }

    private Map<String, List<Proto>> protos() {
        if (fixed != null) return fixed;
        Map<String, List<Proto>> p = protos;
        if (p != null) return p;
        if (LOADING.get() != null) return Map.of(); // classes loaded while reading the configs are never enum targets
        synchronized (EnumExtender.class) {
            if (protos != null) return protos;
            LOADING.set(Boolean.TRUE);
            try {
                protos = load(EnumExtender.class.getClassLoader());
            } finally {
                LOADING.remove();
            }
            return protos;
        }
    }

    static Map<String, List<Proto>> load(ClassLoader cl) {
        List<Proto> all = new ArrayList<>();
        try {
            Enumeration<URL> tomls = cl.getResources("META-INF/neoforge.mods.toml");
            while (tomls.hasMoreElements()) {
                URL toml = tomls.nextElement();
                String text = read(toml);
                String mod = tomlString(text, "modId");
                String path = tomlString(text, "enumExtensions");
                if (mod == null || path == null) continue;
                String base = toml.toString();
                URL cfg = new URL(base.substring(0, base.length() - "META-INF/neoforge.mods.toml".length()) + path);
                parse(mod, cfg, all);
            }
        } catch (Exception e) {
            reject(null, "reading enumextensions.json", e.toString());
        }
        Map<String, List<Proto>> byEnum = group(all);
        if (!byEnum.isEmpty()) System.out.println("[Keystone] enum extensions: " + all.size() + " entr(y/ies) for " + byEnum.keySet());
        return byEnum;
    }

    /** FML order: by owning mod id, then field name; grouped per enum. Identical on every side for identical mods. */
    static Map<String, List<Proto>> group(List<Proto> all) {
        List<Proto> sorted = new ArrayList<>(all);
        sorted.sort(Comparator.comparing(Proto::mod).thenComparing(Proto::field));
        Map<String, List<Proto>> byEnum = new LinkedHashMap<>();
        for (Proto pr : sorted) byEnum.computeIfAbsent(pr.enumName(), k -> new ArrayList<>()).add(pr);
        return byEnum;
    }

    private final Map<String, List<Proto>> fixed;

    public EnumExtender() { this(null); }

    /** Tests: a fixed prototype set instead of the mods' enumextensions.json files. */
    EnumExtender(Map<String, List<Proto>> fixed) { this.fixed = fixed; }

    /** First top-level-ish {@code key = "value"} of the first [[mods]] block (Keystone writes the converted toml). */
    static String tomlString(String toml, String key) {
        for (String line : toml.split("\n")) {
            String l = line.trim();
            if (!l.startsWith(key)) continue;
            String rest = l.substring(key.length()).trim();
            if (!rest.startsWith("=")) continue;
            rest = rest.substring(1).trim();
            if (rest.length() >= 2 && (rest.charAt(0) == '"' || rest.charAt(0) == '\'')) {
                int end = rest.indexOf(rest.charAt(0), 1);
                if (end > 0) return rest.substring(1, end);
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    static void parse(String mod, URL cfg, List<Proto> out) throws Exception {
        Object root = MiniJson.parse(read(cfg));
        Object entries = root instanceof Map<?, ?> m ? m.get("entries") : null;
        if (!(entries instanceof List<?> list)) {
            reject(mod, cfg.toString(), "no \"entries\" array");
            return;
        }
        for (Object o : list) {
            if (!(o instanceof Map<?, ?> e)) { reject(mod, cfg.toString(), "entry is not an object"); continue; }
            Object en = e.get("enum"), name = e.get("name"), ctor = e.get("constructor"), params = e.get("parameters");
            if (!(en instanceof String) || !(name instanceof String) || !(ctor instanceof String) || params == null) {
                reject(mod, String.valueOf(name), "entry needs enum, name, constructor and parameters");
                continue;
            }
            String internal = ((String) en).replace('.', '/');
            if (internal.startsWith("L") && internal.endsWith(";")) internal = internal.substring(1, internal.length() - 1);
            out.add(new Proto(mod, internal, (String) name, (String) ctor, params, cfg.toString()));
        }
    }

    private static String read(URL u) throws Exception {
        try (InputStream in = u.openStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Off in unit tests (no loader running, so no crash-report files). */
    static volatile boolean REPORT_FAILURES = true;

    static void reject(String mod, String what, String why) {
        String msg = "enum extension " + what + (mod != null ? " (" + mod + ")" : "") + " rejected: " + why;
        REJECTED.add(msg);
        System.err.println("[Keystone] " + msg);
        if (mod != null && REPORT_FAILURES) {
            try {
                dev.keystone.loader.KeystoneLoader.compatFailure(mod, mod, "", "extend enum " + what, new IllegalStateException(why));
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public byte[] transform(String internalName, byte[] bytes) {
        List<Proto> list = protos().get(internalName);
        if (list == null || list.isEmpty()) return bytes;
        ClassNode cn = new ClassNode();
        new ClassReader(bytes).accept(cn, 0);
        List<Proto> accepted = validate(cn, list);
        if (accepted.isEmpty()) return bytes;
        apply(cn, accepted);
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cn.accept(cw);
        List<String> names = new ArrayList<>();
        for (Proto p : accepted) names.add(p.field());
        APPLIED.put(internalName.replace('/', '.'), names);
        System.out.println("[Keystone] extended enum " + internalName.replace('/', '.') + " with " + names);
        return cw.toByteArray();
    }

    // ---- validation -------------------------------------------------------------------------------------------

    private static List<Proto> validate(ClassNode cn, List<Proto> list) {
        String en = cn.name.replace('/', '.');
        if ((cn.access & Opcodes.ACC_ENUM) == 0) {
            for (Proto p : list) reject(p.mod(), en + "." + p.field(), "target is not an enum");
            return List.of();
        }
        Vanilla vanilla = VANILLA.get(cn.name);
        if (vanilla == null && (cn.interfaces == null || !cn.interfaces.contains(EXTENSIBLE))) {
            for (Proto p : list) reject(p.mod(), en + "." + p.field(), "enum is not extensible (no IExtensibleEnum; not a NeoForge-patched vanilla enum Keystone backs)");
            return List.of();
        }
        if (hasAnnotation(cn.invisibleAnnotations, "IndexedEnum") || hasAnnotation(cn.visibleAnnotations, "IndexedEnum")
                || hasAnnotation(cn.invisibleAnnotations, "NamedEnum") || hasAnnotation(cn.visibleAnnotations, "NamedEnum")) {
            for (Proto p : list) reject(p.mod(), en + "." + p.field(), "@IndexedEnum/@NamedEnum enums are not supported by Keystone yet");
            return List.of();
        }
        MethodNode values = method(cn, "$values", "()[L" + cn.name + ";");
        MethodNode clinit = method(cn, "<clinit>", "()V");
        if (values == null || clinit == null || findValuesCall(cn, clinit) == null) {
            for (Proto p : list) reject(p.mod(), en + "." + p.field(), "enum shape not supported (needs javac $values() called from <clinit>)");
            return List.of();
        }
        Set<String> ctors = new HashSet<>();
        for (MethodNode m : cn.methods) {
            if (!m.name.equals("<init>")) continue;
            if (vanilla != null ? vanilla.reserved().contains(m.desc)
                    : hasAnnotation(m.invisibleAnnotations, "ReservedConstructor") || hasAnnotation(m.visibleAnnotations, "ReservedConstructor")) continue;
            ctors.add(m.desc);
        }
        if (vanilla != null) for (Bridge b : vanilla.bridges()) ctors.add(b.desc());
        Set<String> existing = new HashSet<>();
        for (FieldNode f : cn.fields) existing.add(f.name);
        List<Proto> ok = new ArrayList<>();
        for (Proto p : list) {
            String what = en + "." + p.field();
            String err = check(p, ctors, existing);
            if (err != null) { reject(p.mod(), what, err); continue; }
            existing.add(p.field());
            ok.add(p);
        }
        return ok;
    }

    private static String check(Proto p, Set<String> ctors, Set<String> existing) {
        if (!isIdentifier(p.field())) return "name is not a valid Java identifier";
        if (!p.field().toLowerCase(Locale.ROOT).startsWith(p.mod().toLowerCase(Locale.ROOT))) return "name must be prefixed with the mod id " + p.mod();
        if (existing.contains(p.field())) return "duplicate field name";
        Type ctor;
        try {
            ctor = Type.getMethodType(p.ctorDesc());
        } catch (RuntimeException e) {
            return "bad constructor descriptor " + p.ctorDesc();
        }
        if (ctor.getReturnType() != Type.VOID_TYPE) return "constructor descriptor must return V";
        String full = fullDesc(p.ctorDesc());
        if (!ctors.contains(full)) return "constructor " + p.ctorDesc() + " does not exist or is reserved";
        Type[] args = ctor.getArgumentTypes();
        Object params = p.params();
        if (params instanceof List<?> l) {
            if (l.size() != args.length) return "parameter count " + l.size() + " does not match constructor " + p.ctorDesc();
            for (int i = 0; i < args.length; i++) {
                String e = constantError(args[i], l.get(i));
                if (e != null) return "parameter " + i + ": " + e;
            }
            return null;
        }
        if (params instanceof Map<?, ?> m) {
            Object cls = m.get("class");
            if (!(cls instanceof String)) return "parameter reference needs a class";
            if (m.get("field") instanceof String) return null;
            if (m.get("method") instanceof String) return null;
            return "parameter reference needs field or method";
        }
        return "parameters must be a list or an object";
    }

    private static String constantError(Type t, Object v) {
        switch (t.getSort()) {
            case Type.BOOLEAN: return v instanceof Boolean ? null : "expected boolean";
            case Type.CHAR: return v instanceof String s && s.length() == 1 ? null : "expected single character";
            case Type.BYTE: case Type.SHORT: case Type.INT: case Type.LONG:
                return v instanceof Double d && d == Math.rint(d) ? null : "expected integer";
            case Type.FLOAT: case Type.DOUBLE: return v instanceof Double ? null : "expected number";
            case Type.OBJECT:
                if (v == null) return null;
                if (t.getInternalName().equals("java/lang/String") && v instanceof String) return null;
                return "only null or String constants are supported for " + t.getClassName() + " (use an EnumProxy field or a method reference)";
            default: return v == null ? null : "unsupported constant type " + t.getClassName();
        }
    }

    // ---- code generation --------------------------------------------------------------------------------------

    private static void apply(ClassNode cn, List<Proto> list) {
        Vanilla vanilla = VANILLA.get(cn.name);
        if (vanilla != null) for (Bridge b : vanilla.bridges()) addBridge(cn, b, list);
        Type self = Type.getObjectType(cn.name);
        int vanillaCount = 0;
        for (FieldNode f : cn.fields) {
            if ((f.access & Opcodes.ACC_ENUM) != 0 && f.desc.equals(self.getDescriptor())) vanillaCount++;
            else break;
        }
        // NeoForge counts the leading enum constant fields; javac emits them first. Count all as a fallback.
        if (vanillaCount == 0) for (FieldNode f : cn.fields) if ((f.access & Opcodes.ACC_ENUM) != 0) vanillaCount++;
        int insertAt = 0;
        for (int i = 0; i < cn.fields.size(); i++) if ((cn.fields.get(i).access & Opcodes.ACC_ENUM) != 0) insertAt = i + 1;
        for (int i = 0; i < list.size(); i++) {
            cn.fields.add(insertAt + i, new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_ENUM,
                    list.get(i).field(), self.getDescriptor(), null, null));
        }
        MethodNode clinit = method(cn, "<clinit>", "()V");
        MethodInsnNode valuesCall = findValuesCall(cn, clinit);
        InsnList create = new InsnList();
        for (int i = 0; i < list.size(); i++) {
            Proto p = list.get(i);
            create.add(new TypeInsnNode(Opcodes.NEW, cn.name));
            create.add(new InsnNode(Opcodes.DUP));
            create.add(new LdcInsnNode(p.field()));
            create.add(pushInt(vanillaCount + i));
            loadParams(create, p);
            create.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, cn.name, "<init>", fullDesc(p.ctorDesc()), false));
            create.add(new FieldInsnNode(Opcodes.PUTSTATIC, cn.name, p.field(), self.getDescriptor()));
        }
        clinit.instructions.insertBefore(valuesCall, create);

        MethodNode values = method(cn, "$values", "()[L" + cn.name + ";");
        for (AbstractInsnNode n = values.instructions.getFirst(); n != null; n = n.getNext()) {
            if (n.getOpcode() != Opcodes.ARETURN) continue;
            InsnList grow = new InsnList();
            grow.add(pushInt(vanillaCount + list.size()));
            grow.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/util/Arrays", "copyOf", "([Ljava/lang/Object;I)[Ljava/lang/Object;", false));
            grow.add(new TypeInsnNode(Opcodes.CHECKCAST, "[L" + cn.name + ";"));
            for (int i = 0; i < list.size(); i++) {
                grow.add(new InsnNode(Opcodes.DUP));
                grow.add(pushInt(vanillaCount + i));
                grow.add(new FieldInsnNode(Opcodes.GETSTATIC, cn.name, list.get(i).field(), self.getDescriptor()));
                grow.add(new InsnNode(Opcodes.AASTORE));
            }
            values.instructions.insertBefore(n, grow);
        }

        // After the class is initialised, hand each new constant to its EnumProxy (FieldReference parameters).
        for (AbstractInsnNode n = clinit.instructions.getFirst(); n != null; n = n.getNext()) {
            if (n.getOpcode() != Opcodes.RETURN) continue;
            InsnList set = new InsnList();
            for (Proto p : list) {
                if (!(p.params() instanceof Map<?, ?> m) || !(m.get("field") instanceof String f)) continue;
                set.add(new FieldInsnNode(Opcodes.GETSTATIC, owner(m), f, "L" + PROXY + ";"));
                set.add(new FieldInsnNode(Opcodes.GETSTATIC, cn.name, p.field(), self.getDescriptor()));
                set.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, PROXY, "setValue", "(Ljava/lang/Enum;)V", false));
            }
            clinit.instructions.insertBefore(n, set);
        }
    }

    private static void addBridge(ClassNode cn, Bridge b, List<Proto> list) {
        boolean used = false;
        for (Proto p : list) used |= fullDesc(p.ctorDesc()).equals(b.desc());
        if (!used || method(cn, "<init>", b.desc()) != null) return;
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "<init>", b.desc(), null, null);
        InsnList c = m.instructions;
        c.add(new VarInsnNode(Opcodes.ALOAD, 0));
        c.add(new VarInsnNode(Opcodes.ALOAD, 1));
        c.add(new VarInsnNode(Opcodes.ILOAD, 2));
        if (b.kind() == ICONS) {
            c.add(new InsnNode(Opcodes.ICONST_0));
            c.add(new TypeInsnNode(Opcodes.ANEWARRAY, "net/minecraft/world/item/ItemStack"));
            c.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, cn.name, "<init>", b.delegateDesc(), false));
            c.add(new VarInsnNode(Opcodes.ALOAD, 0));
            c.add(new VarInsnNode(Opcodes.ALOAD, 3));
            c.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "recipeBookIcons", "(Ljava/lang/Object;Ljava/util/function/Supplier;)V", false));
        } else if (b.kind() == DISPLAY_CONTEXT) {
            c.add(new VarInsnNode(Opcodes.ILOAD, 3));
            c.add(new VarInsnNode(Opcodes.ILOAD, 2));
            c.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "displayContextId", "(II)I", false));
            c.add(new VarInsnNode(Opcodes.ALOAD, 4));
            c.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, cn.name, "<init>", b.delegateDesc(), false));
            c.add(new VarInsnNode(Opcodes.ALOAD, 0));
            c.add(new VarInsnNode(Opcodes.ALOAD, 5));
            c.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "displayContext", "(Ljava/lang/Object;Ljava/lang/String;)V", false));
        } else {
            c.add(new VarInsnNode(Opcodes.ILOAD, 3));
            c.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, cn.name, "<init>", b.delegateDesc(), false));
            c.add(new VarInsnNode(Opcodes.ALOAD, 0));
            c.add(new VarInsnNode(Opcodes.ALOAD, 4));
            c.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "armPose", "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
        }
        c.add(new InsnNode(Opcodes.RETURN));
        cn.methods.add(m);
    }

    private static void loadParams(InsnList c, Proto p) {
        Type[] args = Type.getArgumentTypes(p.ctorDesc());
        if (p.params() instanceof List<?> l) {
            for (int i = 0; i < args.length; i++) pushConstant(c, args[i], l.get(i));
            return;
        }
        Map<?, ?> m = (Map<?, ?>) p.params();
        String owner = owner(m);
        for (int i = 0; i < args.length; i++) {
            if (m.get("field") instanceof String f) {
                c.add(new FieldInsnNode(Opcodes.GETSTATIC, owner, f, "L" + PROXY + ";"));
                c.add(pushInt(i));
                c.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, PROXY, "getParameter", "(I)Ljava/lang/Object;", false));
            } else {
                c.add(pushInt(i));
                pushClass(c, args[i]);
                c.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, (String) m.get("method"), "(ILjava/lang/Class;)Ljava/lang/Object;", false));
            }
            unbox(c, args[i]);
        }
    }

    private static String owner(Map<?, ?> m) {
        String o = ((String) m.get("class")).replace('.', '/');
        if (o.startsWith("L") && o.endsWith(";")) o = o.substring(1, o.length() - 1);
        return o;
    }

    private static void pushConstant(InsnList c, Type t, Object v) {
        switch (t.getSort()) {
            case Type.BOOLEAN -> c.add(new InsnNode((Boolean) v ? Opcodes.ICONST_1 : Opcodes.ICONST_0));
            case Type.CHAR -> c.add(pushInt(((String) v).charAt(0)));
            case Type.BYTE, Type.SHORT, Type.INT -> c.add(pushInt(((Double) v).intValue()));
            case Type.LONG -> c.add(new LdcInsnNode(((Double) v).longValue()));
            case Type.FLOAT -> c.add(new LdcInsnNode(((Double) v).floatValue()));
            case Type.DOUBLE -> c.add(new LdcInsnNode((Double) v));
            default -> c.add(v == null ? new InsnNode(Opcodes.ACONST_NULL) : new LdcInsnNode(v));
        }
    }

    private static void pushClass(InsnList c, Type t) {
        String box = boxName(t);
        if (box != null) c.add(new FieldInsnNode(Opcodes.GETSTATIC, box, "TYPE", "Ljava/lang/Class;"));
        else c.add(new LdcInsnNode(t));
    }

    private static void unbox(InsnList c, Type t) {
        String box = boxName(t);
        if (box == null) {
            if (!t.getDescriptor().equals("Ljava/lang/Object;")) c.add(new TypeInsnNode(Opcodes.CHECKCAST, t.getInternalName()));
            return;
        }
        // Same as ASM GeneratorAdapter.unbox (used by FML): Number for numeric types, the wrapper for char/boolean.
        String owner = t.getSort() == Type.CHAR || t.getSort() == Type.BOOLEAN ? box : "java/lang/Number";
        c.add(new TypeInsnNode(Opcodes.CHECKCAST, owner));
        c.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner, t.getClassName() + "Value", "()" + t.getDescriptor(), false));
    }

    private static String boxName(Type t) {
        return switch (t.getSort()) {
            case Type.BOOLEAN -> "java/lang/Boolean";
            case Type.CHAR -> "java/lang/Character";
            case Type.BYTE -> "java/lang/Byte";
            case Type.SHORT -> "java/lang/Short";
            case Type.INT -> "java/lang/Integer";
            case Type.LONG -> "java/lang/Long";
            case Type.FLOAT -> "java/lang/Float";
            case Type.DOUBLE -> "java/lang/Double";
            default -> null;
        };
    }

    // ---- helpers ----------------------------------------------------------------------------------------------

    static String fullDesc(String ctorDesc) {
        return "(Ljava/lang/String;I" + ctorDesc.substring(1);
    }

    private static AbstractInsnNode pushInt(int v) {
        if (v >= -1 && v <= 5) return new InsnNode(Opcodes.ICONST_0 + v);
        if (v >= Byte.MIN_VALUE && v <= Byte.MAX_VALUE) return new IntInsnNode(Opcodes.BIPUSH, v);
        if (v >= Short.MIN_VALUE && v <= Short.MAX_VALUE) return new IntInsnNode(Opcodes.SIPUSH, v);
        return new LdcInsnNode(v);
    }

    private static MethodNode method(ClassNode cn, String name, String desc) {
        for (MethodNode m : cn.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    private static MethodInsnNode findValuesCall(ClassNode cn, MethodNode clinit) {
        for (AbstractInsnNode n = clinit.instructions.getFirst(); n != null; n = n.getNext()) {
            if (n instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESTATIC && mi.owner.equals(cn.name) && mi.name.equals("$values")) return mi;
        }
        return null;
    }

    private static boolean hasAnnotation(List<AnnotationNode> list, String simple) {
        if (list == null) return false;
        for (AnnotationNode a : list) if (a.desc.endsWith("/" + simple + ";")) return true;
        return false;
    }

    private static boolean isIdentifier(String s) {
        if (s.isEmpty() || !Character.isJavaIdentifierStart(s.charAt(0))) return false;
        for (int i = 1; i < s.length(); i++) if (!Character.isJavaIdentifierPart(s.charAt(i))) return false;
        return true;
    }
}
