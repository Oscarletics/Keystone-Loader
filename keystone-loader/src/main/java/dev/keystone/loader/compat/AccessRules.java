package dev.keystone.loader.compat;

import dev.keystone.loader.transform.ClassTransformer;
import org.objectweb.asm.*;

import java.util.*;

/**
 * Fabric access wideners and Forge access transformers, applied to Minecraft classes as they load. Converted mods have
 * already had their names translated to Mojang's, so both formats only need parsing here.
 */
public final class AccessRules implements ClassTransformer {
    private static final int OPEN = 1, EXTEND = 2, MUTABLE = 4, PROTECTED_ONLY = 8; // PROTECTED_ONLY: widen to protected, not public
    private final Map<String, Integer> classes = new HashMap<String, Integer>();
    private final Map<String, Integer> members = new HashMap<String, Integer>(); // owner.name+desc / owner.name: / owner.name(*

    /** @return number of rules */ public int size() { int n = classes.size() + members.size(); for (Map<String, Integer> m : bySuper.values()) n += m.size(); return n; }

    /**
     * @param text access widener (v1/v2) or access transformer file
     * @param source file name, for messages
     */
    public void add(String text, String source) {
        // Fabric access wideners; "classTweaker v1" is the same format under its 26.x name (".classtweaker" files)
        boolean aw = text.trim().startsWith("accessWidener") || text.trim().startsWith("classTweaker");
        for (String raw : text.split("\n")) {
            String l = raw.replaceAll("#.*", "").trim();
            if (l.isEmpty() || l.startsWith("accessWidener") || l.startsWith("classTweaker")) continue;
            String[] p = l.split("\\s+");
            if (aw) {
                String kind = p[0].replace("transitive-", "");
                int flag = kind.equals("accessible") ? OPEN : kind.equals("extendable") ? EXTEND | OPEN : kind.equals("mutable") ? MUTABLE : 0;
                if (p.length >= 3 && p[1].equals("class")) merge(classes, p[2], flag);
                else if (p.length >= 5 && p[1].equals("method")) { merge(members, p[2] + "." + p[3] + p[4], flag); merge(classes, p[2], 0); }
                else if (p.length >= 5 && p[1].equals("field")) { merge(members, p[2] + "." + p[3] + ":", flag); merge(classes, p[2], 0); }
            } else if (p.length >= 2) {
                int flag = (p[0].startsWith("public") || p[0].startsWith("protected")) ? OPEN : 0;
                if (p[0].endsWith("-f")) flag |= MUTABLE | EXTEND;
                String owner = p[1].replace('.', '/');
                if (p.length == 2) { merge(classes, owner, flag); continue; }
                String m = p[2];
                int paren = m.indexOf('(');
                merge(classes, owner, 0);
                if (paren > 0) merge(members, owner + "." + m, flag);
                else if (m.equals("*") || m.equals("*()")) merge(members, owner + ".*", flag);
                else merge(members, owner + "." + m + ":", flag);
            }
        }
    }

    private void merge(Map<String, Integer> m, String k, int f) {
        Integer o = m.get(k); m.put(k, o == null ? f : o | f);
        // a nested class's access also lives in its outer class's InnerClasses table
        if (m == classes && f != 0) for (int i = k.lastIndexOf('$'); i > 0; i = k.lastIndexOf('$', i - 1)) if (!classes.containsKey(k.substring(0, i))) classes.put(k.substring(0, i), 0);
    }

    // --- single rules, used by AccessNeeds (derived from what converted mods reference) ---
    /** Opens a class (public) and/or makes it extendable. */
    void openClass(String owner, boolean open, boolean extend) { merge(classes, owner, (open ? OPEN : 0) | (extend ? EXTEND : 0)); }
    /** Widens a method: public, or protected when {@code protectedOnly}; {@code unfinal} removes final. */
    void openMethod(String owner, String name, String desc, boolean open, boolean protectedOnly, boolean unfinal) {
        merge(classes, owner, 0); merge(members, owner + "." + name + desc, (open ? OPEN : 0) | (open && protectedOnly ? PROTECTED_ONLY : 0) | (unfinal ? EXTEND : 0));
    }
    /** Widens a field to public and/or removes final. */
    void openField(String owner, String name, boolean open, boolean mutable) { merge(classes, owner, 0); merge(members, owner + "." + name + ":", (open ? OPEN : 0) | (mutable ? MUTABLE : 0)); }

    // --- rules by class hierarchy (NeoForge 26.x generates these at build time instead of listing them) ---
    private final Map<String, Map<String, Integer>> bySuper = new HashMap<String, Map<String, Integer>>(); // super -> member ("<init>", name, or "" = the class) -> flag
    private final Map<String, Set<String>> supersCache = new HashMap<String, Set<String>>();
    private java.util.function.Function<String, byte[]> classBytes;

    /** @param lookup reads a class file by internal name (null when absent), used to walk class hierarchies */
    public void setClassLookup(java.util.function.Function<String, byte[]> lookup) { classBytes = lookup; }

    /**
     * Widens a member in every class that extends or implements {@code superName} (transitively).
     * @param member "&lt;init&gt;" for constructors, a method name, or "" for the class itself
     */
    public void addForSubclasses(String superName, String member, boolean isPublic) {
        Map<String, Integer> m = bySuper.get(superName);
        if (m == null) bySuper.put(superName, m = new HashMap<String, Integer>());
        m.put(member, OPEN | (isPublic ? 0 : PROTECTED_ONLY));
    }
    /** Widens every field of {@code owner} whose descriptor is {@code desc} (or every field when desc is "*"). */
    public void addFieldsOfType(String owner, String desc, boolean isPublic) { merge(classes, owner, 0); merge(members, owner + ".*:" + desc, OPEN | (isPublic ? 0 : PROTECTED_ONLY)); }
    /** Widens every method of {@code owner} returning {@code returnDesc}. */
    public void addMethodsReturning(String owner, String returnDesc, boolean isPublic) { merge(classes, owner, 0); merge(members, owner + ".*()" + returnDesc, OPEN | (isPublic ? 0 : PROTECTED_ONLY)); }

    /** The NeoForge 26.x build-generated access rules, written from their description (field/method groups by type or hierarchy). */
    public void addNeoForgeGenerated() {
        String rk = "Lnet/minecraft/resources/ResourceKey;";
        addFieldsOfType("net/minecraft/world/item/CreativeModeTabs", rk, true);                       // creative tab ids
        addFieldsOfType("net/minecraft/client/renderer/RenderPipelines", "Lcom/mojang/blaze3d/pipeline/RenderPipeline$Snippet;", true);
        addMethodsReturning("net/minecraft/world/level/levelgen/NoiseGeneratorSettings", "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;", true);
        addMethodsReturning("net/minecraft/data/recipes/RecipeProvider", "Lnet/minecraft/advancements/Criterion;", false);
        addFieldsOfType("net/minecraft/world/level/biome/BiomeSpecialEffects$Builder", "*", false);
        addForSubclasses("net/minecraft/world/level/block/Block", "<init>", true);                    // block constructors
        addForSubclasses("net/minecraft/client/particle/Particle", "<init>", true);                   // particle constructors
        addForSubclasses("net/minecraft/world/entity/monster/skeleton/AbstractSkeleton", "getStepSound", false);
        addForSubclasses("net/minecraft/world/entity/npc/villager/VillagerTrades$ItemListing", "", true);
        addForSubclasses("net/minecraft/world/entity/npc/villager/VillagerTrades$ItemListing", "<init>", true);
        addForSubclasses("net/minecraft/client/gui/components/debug/DebugScreenEntry", "*:Lnet/minecraft/resources/Identifier;", true);
    }

    private Set<String> supers(String n) {
        Set<String> r = supersCache.get(n);
        if (r != null) return r;
        r = new HashSet<String>();
        supersCache.put(n, r); // cycle guard
        byte[] b = classBytes == null || n.startsWith("java/") ? null : classBytes.apply(n);
        if (b != null) {
            ClassReader cr = new ClassReader(b);
            List<String> direct = new ArrayList<String>();
            if (cr.getSuperName() != null) direct.add(cr.getSuperName());
            direct.addAll(Arrays.asList(cr.getInterfaces()));
            for (String d : direct) { r.add(d); r.addAll(supers(d)); }
        }
        return r;
    }

    /** Member flags from hierarchy rules that apply to class {@code n}, or null. */
    private Map<String, Integer> hierarchyRules(String n) {
        if (bySuper.isEmpty() || !n.startsWith("net/minecraft/") || n.startsWith("net/minecraft/server/packs/")) return null;
        Map<String, Integer> out = null;
        for (String sup : supers(n)) {
            Map<String, Integer> m = bySuper.get(sup);
            if (m == null) continue;
            if (out == null) out = new HashMap<String, Integer>();
            for (Map.Entry<String, Integer> e : m.entrySet()) { Integer o = out.get(e.getKey()); out.put(e.getKey(), o == null ? e.getValue() : o | e.getValue()); }
        }
        return out;
    }

    @Override public boolean handles(String n) { return classes.containsKey(n) || hierarchyRules(n) != null; }

    @Override public byte[] transform(String name, byte[] bytes) {
        ClassReader cr = new ClassReader(bytes);
        ClassWriter cw = new ClassWriter(cr, 0);
        final Map<String, Integer> hr = hierarchyRules(name);
        Integer cls = classes.get(name);
        if (hr != null && hr.get("") != null) cls = cls == null ? hr.get("") : cls | hr.get("");
        final int cf = cls == null ? 0 : cls;
        cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
            @Override public void visit(int v, int a, String n, String s, String sup, String[] itf) { super.visit(v, apply(a, cf, true), n, s, sup, itf); }
            @Override public void visitInnerClass(String n, String o, String in, int a) {
                Integer f = classes.get(n);
                super.visitInnerClass(n, o, in, f == null ? a : apply(a, f, true));
            }
            @Override public FieldVisitor visitField(int a, String n, String d, String s, Object v) {
                Integer f = members.get(name + "." + n + ":");
                Integer all = members.get(name + ".*");
                if (all != null) f = f == null ? all : f | all;
                for (Integer t : new Integer[] {members.get(name + ".*:" + d), members.get(name + ".*:*"), hr == null ? null : hr.get("*:" + d)})
                    if (t != null) f = f == null ? t : f | t;
                return super.visitField(f == null ? a : apply(a, f, false), n, d, s, v);
            }
            @Override public MethodVisitor visitMethod(int a, String n, String d, String s, String[] e) {
                Integer f = members.get(name + "." + n + d);
                if (!n.equals("<clinit>")) for (Integer t : new Integer[] {members.get(name + ".*()"),
                        members.get(name + ".*()" + Type.getReturnType(d).getDescriptor()), hr == null ? null : hr.get(n)})
                    if (t != null) f = f == null ? t : f | t;
                return super.visitMethod(f == null ? a : apply(a, f, false), n, d, s, e);
            }
        }, 0);
        return cw.toByteArray();
    }

    /**
     * Build tool: writes a copy of a jar with an access widener applied (used to compile Fabric API signatures).
     * @param args input jar, widener file, output jar
     * @throws java.io.IOException on failure
     */
    public static void main(String[] args) throws java.io.IOException {
        AccessRules r = new AccessRules();
        r.add(new String(java.nio.file.Files.readAllBytes(new java.io.File(args[1]).toPath()), java.nio.charset.StandardCharsets.UTF_8), args[1]);
        try (java.util.zip.ZipFile in = new java.util.zip.ZipFile(args[0]);
             java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(args[2]))) {
            for (java.util.zip.ZipEntry e : java.util.Collections.list(in.entries())) {
                if (e.isDirectory()) continue;
                byte[] b;
                try (java.io.InputStream s = in.getInputStream(e)) { b = dev.keystone.loader.remap.JarRemapper.readAll(s); }
                String n = e.getName();
                if (n.endsWith(".class") && r.handles(n.substring(0, n.length() - 6))) b = r.transform(n.substring(0, n.length() - 6), b);
                out.putNextEntry(new java.util.zip.ZipEntry(n));
                out.write(b);
                out.closeEntry();
            }
        }
    }

    private static int apply(int a, int f, boolean cls) {
        if ((f & OPEN) != 0 && (f & PROTECTED_ONLY) != 0 && (f & ~PROTECTED_ONLY & ~OPEN) == 0 && (a & Opcodes.ACC_PUBLIC) == 0) a = (a & ~Opcodes.ACC_PRIVATE) | Opcodes.ACC_PROTECTED;
        else if ((f & OPEN) != 0) a = (a & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
        if ((f & (EXTEND | MUTABLE)) != 0) a &= ~Opcodes.ACC_FINAL;
        return a;
    }
}
