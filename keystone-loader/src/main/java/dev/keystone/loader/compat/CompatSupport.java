package dev.keystone.loader.compat;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.remap.GameRemapper;
import dev.keystone.loader.transform.KeystoneClassLoader;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipFile;

/** Glue between the launcher, the converter and the adapter's compatibility runtimes. */
public final class CompatSupport {
    private static final List<ConvertedMod> all = new ArrayList<ConvertedMod>();
    private static final Map<String, CompatRuntime> runtimes = new HashMap<String, CompatRuntime>();
    private static ClassLoader loader;

    private CompatSupport() {}

    /**
     * @param mc game version
     * @param side client or server
     * @param classpath game jar (Mojang names), libraries, adapter
     * @param adapter the adapter jar
     * @return a converter (mappings load lazily, only if a mod needs them)
     */
    public static ModConverter converter(String mc, String side, List<File> classpath, File adapter) {
        File cache = GameRemapper.cacheDir();
        final NameMap[] im = new NameMap[1], srg = new NameMap[1];
        final boolean[] srgDone = new boolean[1];
        return new ModConverter(mc, side, cache, new CompatIndex(mc, classpath, adapter),
                () -> { if (im[0] == null) im[0] = Mappings.intermediary(mc, side, cache); return im[0]; },
                () -> { if (!srgDone[0]) { srg[0] = Mappings.srg(mc, side, cache); srgDone[0] = true; } return srg[0]; });
    }

    /** @return every converted mod recorded this run, any status (for the compatibility report) */
    public static synchronized List<ConvertedMod> all() { return new ArrayList<ConvertedMod>(all); }

    /** @param m a converted mod (any status), recorded for the report */
    public static synchronized void record(ConvertedMod m) {
        // nested mods (jar-in-jar) are real mods too: record them first so libraries initialise before their users
        for (ConvertedMod n : m.nested) if (!n.loader.equals("library")) record(n);
        all.add(m);
    }

    /** @return every jar the converter looked at, including blocked ones */
    public static synchronized List<ConvertedMod> converted() { return Collections.unmodifiableList(new ArrayList<ConvertedMod>(all)); }

    /** @return converted mods that will load */
    public static synchronized List<ConvertedMod> loaded() {
        List<ConvertedMod> r = new ArrayList<ConvertedMod>();
        for (ConvertedMod m : all) if (m.jar != null && (m.status == ConvertedMod.Status.CONVERTED || m.status == ConvertedMod.Status.WARNINGS)) r.add(m);
        return r;
    }

    /**
     * Prepares class loading for converted mods: access wideners/transformers and MixinExtras.
     * @param l the game class loader
     */
    public static void setup(KeystoneClassLoader l) {
        loader = l;
        AccessRules rules = new AccessRules();
        if (!loaded().isEmpty()) try (InputStream in = CompatSupport.class.getResourceAsStream("/keystone/compat.accesswidener")) {
            if (in != null) rules.add(new String(dev.keystone.loader.remap.JarRemapper.readAll(in), StandardCharsets.UTF_8), "keystone/compat.accesswidener");
        } catch (IOException e) { KeystoneLoader.logError("Could not read Keystone's compat access rules: " + e); }
        // Forge/NeoForge open some vanilla members to their mods. Keystone does not ship their access transformer files:
        // it opens what the converted mods actually reference but cannot reach (see AccessNeeds).
        Set<String> loaders = new HashSet<String>(); for (ConvertedMod m : loaded()) loaders.add(m.loader);
        final KeystoneClassLoader cl = l;
        java.util.function.Function<String, byte[]> lookup = n -> { try (InputStream in = cl.getResourceAsStream(n + ".class")) { return in == null ? null : dev.keystone.loader.remap.JarRemapper.readAll(in); } catch (IOException e) { return null; } };
        List<java.io.File> patchedLoaderMods = new ArrayList<java.io.File>();
        for (ConvertedMod m : loaded()) if (!"fabric".equals(m.loader)) patchedLoaderMods.add(m.jar);
        if (!patchedLoaderMods.isEmpty()) {
            long t0 = System.currentTimeMillis();
            int n = new AccessNeeds(rules, lookup).run(patchedLoaderMods);
            KeystoneLoader.log("Access needs of " + patchedLoaderMods.size() + " Forge/NeoForge mod(s): " + n + " rule(s) in " + (System.currentTimeMillis() - t0) + " ms");
        }
        // NeoForge 26.x widens some members by rule at build time (creative tab ids, block constructors, ...)
        if (loaders.contains("neoforge") && !KeystoneLoader.gameVersion().startsWith("1.")) {
            rules.setClassLookup(lookup);
            rules.addNeoForgeGenerated();
        }
        for (ConvertedMod m : loaded()) for (String f : m.accessFiles) {
            try (ZipFile z = new ZipFile(m.jar)) {
                if (z.getEntry(f) == null) continue;
                try (InputStream in = z.getInputStream(z.getEntry(f))) { rules.add(new String(dev.keystone.loader.remap.JarRemapper.readAll(in), StandardCharsets.UTF_8), f); }
            } catch (IOException e) { KeystoneLoader.logError("Could not read " + f + " from " + m.jar + ": " + e); }
        }
        // Fabric API's own wideners are transitive: mods compiled against it rely on them (e.g. AppleSkin on 26.x).
        // Its jar is skipped (Keystone provides the API), so apply the transitive rules of its modules. Only on 26.x,
        // where they are already in Mojang names.
        if (!KeystoneLoader.gameVersion().startsWith("1.")) for (ConvertedMod m : all())
            if (m.status == ConvertedMod.Status.SKIPPED && m.source != null && ("fabric-api".equals(m.id) || m.source.getName().startsWith("fabric-api"))) addTransitive(rules, m.source);
        if (!loaded().isEmpty() && l.getResource("net/minecraft/client/Minecraft.class") == null) l.addTransformer(new DistStripper());
        if (rules.size() > 0) { l.addTransformer(rules); KeystoneLoader.log("Access wideners/transformers: " + rules.size() + " rule(s)"); }
    }

    /** Adds the transitive access rules of the Fabric API modules nested in a jar. */
    private static void addTransitive(AccessRules rules, java.io.File jar) {
        try (ZipFile z = new ZipFile(jar)) {
            java.util.Enumeration<? extends java.util.zip.ZipEntry> es = z.entries();
            while (es.hasMoreElements()) {
                java.util.zip.ZipEntry e = es.nextElement();
                if (!e.getName().startsWith("META-INF/jars/") || !e.getName().endsWith(".jar")) continue;
                try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(z.getInputStream(e))) {
                    for (java.util.zip.ZipEntry n; (n = in.getNextEntry()) != null; ) {
                        if (!n.getName().endsWith(".accesswidener") && !n.getName().endsWith(".classtweaker")) continue;
                        String text = new String(dev.keystone.loader.remap.JarRemapper.readAll(in), StandardCharsets.UTF_8);
                        StringBuilder b = new StringBuilder();
                        for (String line : text.split("\n")) if (b.length() == 0 || line.trim().startsWith("transitive-")) b.append(line).append('\n');
                        rules.add(b.toString(), e.getName() + "!" + n.getName());
                    }
                }
            }
        } catch (IOException e) { KeystoneLoader.logError("Could not read Fabric API access rules from " + jar + ": " + e); }
    }

    /** @param m mod @param client running side @return Mixin configs of a converted mod for this side */
    public static List<String> mixins(ConvertedMod m, boolean client) {
        List<String> r = new ArrayList<String>();
        for (String c : m.mixins) {
            int at = c.indexOf('@');
            if (at < 0) r.add(c);
            else if (c.substring(at + 1).equals(client ? "client" : "server")) r.add(c.substring(0, at));
        }
        return r;
    }

    /**
     * Runs a phase for every converted mod. Errors are reported like native mod failures.
     * @param phase main, client or server
     */
    public static void runPhase(String phase) { runPhase(phase, null); }

    private static final Set<String> done = new HashSet<String>();

    /**
     * Runs a phase for the converted mods of one loader only (null = all); each mod runs each phase once.
     * @param phase main, client or server @param onlyLoader e.g. "fabric" for Fabric's early client entrypoints
     */
    public static void runPhase(String phase, String onlyLoader) {
        List<ConvertedMod> mods = loaded();
        String ol = onlyLoader;
        mods.removeIf(m -> (ol != null && !(ol.equals(m.loader) || (ol.equals("fabric") && m.loader.equals("library")))) || !done.add(phase + "|" + m.id));
        if (mods.isEmpty()) return;
        if (runtimes.isEmpty()) for (CompatRuntime r : ServiceLoader.load(CompatRuntime.class, loader)) runtimes.put(r.loader(), r);
        Set<CompatRuntime> used = new LinkedHashSet<CompatRuntime>();
        for (ConvertedMod m : mods) {
            CompatRuntime r = runtimes.get(m.loader.equals("library") ? "fabric" : m.loader);
            if (r == null) {
                if (phase.equals("main")) KeystoneLoader.logError(m.name + ": this Keystone build has no " + m.loader + " compatibility layer for Minecraft " + KeystoneLoader.gameVersion());
                continue;
            }
            used.add(r);
            try {
                long t = System.nanoTime();
                r.init(m, phase);
                long ms = (System.nanoTime() - t) / 1000000;
                if (ms > 0 || phase.equals("main")) KeystoneLoader.log("Compat: " + m.name + " (" + m.loader + ") " + phase + " phase done in " + ms + " ms");
            } catch (Throwable t) {
                KeystoneLoader.compatFailure(m.id, m.name, m.version, phase.equals("main") ? "initialize" : "initialize (" + phase + ")", t);
            }
        }
        for (CompatRuntime r : used) try { r.afterPhase(phase); } catch (Throwable t) { KeystoneLoader.logError("Compat " + r.loader() + " " + phase + ": " + t); t.printStackTrace(); }
    }

    /** @return the report text (also written to {@code logs/keystone-compat.txt}) */
    public static String report() {
        StringBuilder b = new StringBuilder("Keystone compatibility report (Minecraft " + KeystoneLoader.gameVersion() + ")\n");
        for (ConvertedMod m : converted()) {
            b.append("\n* ").append(m.summary()).append('\n');
            if (!m.reason.isEmpty() && m.status != ConvertedMod.Status.BLOCKED && m.status != ConvertedMod.Status.SKIPPED) b.append("    ").append(m.reason).append('\n');
            for (String w : m.warnings) b.append("    warning: ").append(w).append('\n');
            int n = 0;
            for (String u : m.unmappable) { if (n++ == 40) { b.append("    ... ").append(m.unmappable.size() - 40).append(" more\n"); break; } b.append("    unresolved: ").append(u).append('\n'); }
            for (ConvertedMod x : m.nested) b.append("    nested: ").append(x.summary()).append('\n');
        }
        return b.toString();
    }

    /** Writes {@code logs/keystone-compat.txt} and logs one line per mod. */
    public static void writeReport() {
        if (converted().isEmpty()) return;
        for (ConvertedMod m : converted()) KeystoneLoader.log("Compat: " + m.summary());
        File f = new File("logs/keystone-compat.txt");
        try {
            f.getParentFile().mkdirs();
            java.nio.file.Files.write(f.toPath(), report().getBytes(StandardCharsets.UTF_8));
            KeystoneLoader.log("Compatibility report: " + f.getPath());
        } catch (IOException e) { KeystoneLoader.logError("Could not write " + f + ": " + e); }
    }
}
