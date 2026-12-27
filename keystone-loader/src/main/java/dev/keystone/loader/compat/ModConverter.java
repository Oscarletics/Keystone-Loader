package dev.keystone.loader.compat;

import dev.keystone.loader.KeystoneLoader;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.Supplier;
import java.util.jar.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

/**
 * First-run conversion of Fabric, Forge and NeoForge mod jars (see docs/COMPAT.md):
 * <ol>
 *   <li><b>Scan</b> the jar and detect its loader from {@code fabric.mod.json}, {@code META-INF/neoforge.mods.toml} or {@code META-INF/mods.toml}.</li>
 *   <li><b>Check</b> the declared Minecraft range: converted mods stay tied to their original game version.</li>
 *   <li><b>Remap</b> intermediary (Fabric) or SRG (Forge 1.20.1) names to Mojang's, in bytecode, refmaps, access wideners and transformers.</li>
 *   <li><b>Rewrite</b> calls the compatibility layer implements differently (NeoForge/Forge {@code addListener(Consumer)} gets its event type).</li>
 *   <li><b>Analyse</b> every reference against the game jar and Keystone's compatibility classes and list what can't be resolved.</li>
 *   <li><b>Cache</b> the converted jar in {@code ~/.keystone/cache/converted}, keyed by the jar's SHA-256, game version and converter version.</li>
 * </ol>
 */
public final class ModConverter {
    /** Bump when the output format or rewrite rules change: invalidates the cache. 87 retargets patched @Inject overloads onto the vanilla method. */
    public static final int FORMAT = 87;
    static final String[] SHIM_PREFIXES = {"net/fabricmc/", "net/neoforged/", "net/minecraftforge/"};
    /** Fabric API / loader mod ids that Keystone's compatibility layer stands in for. */
    static final Set<String> PROVIDED_IDS = new HashSet<String>(Arrays.asList("minecraft", "java", "fabricloader", "fabric", "fabric-api",
            "fabric-api-base", "forge", "neoforge", "mixinextras", "fabric-language-java"));

    private final String mc, side;
    private final File cacheDir;
    private final CompatIndex index;
    private final Supplier<NameMap> intermediary, srg;
    private final String shimKey;

    /**
     * @param mc running game version
     * @param side "client" or "server"
     * @param cacheDir Keystone cache root
     * @param index classes provided by the game and the compatibility layer
     * @param intermediary lazily loads intermediary to Mojang names (Fabric on 1.20.x/1.21.x)
     * @param srg lazily loads SRG to Mojang names (Forge 1.20.1), may return null when unsupported
     */
    public ModConverter(String mc, String side, File cacheDir, CompatIndex index, Supplier<NameMap> intermediary, Supplier<NameMap> srg) {
        this.mc = mc; this.side = side; this.cacheDir = new File(cacheDir, "converted"); this.index = index;
        this.intermediary = intermediary; this.srg = srg; this.shimKey = index.fingerprint();
    }

    /** @param jar a jar @return "fabric", "neoforge", "forge" or null */
    public static String detect(File jar) {
        try (ZipFile z = new ZipFile(jar)) { return detect(z); } catch (IOException e) { return null; }
    }

    /** @param zip jar @return "fabric", "forge", "neoforge", or null for Keystone mods and unknown jars */
    public static String detect(ZipFile zip) {
        if (zip.getEntry("keystone.mod.json") != null) return null; // native (or multi-loader with a Keystone manifest)
        if (zip.getEntry("fabric.mod.json") != null) return "fabric";
        if (zip.getEntry("META-INF/neoforge.mods.toml") != null) return "neoforge";
        if (zip.getEntry("META-INF/mods.toml") != null) return "forge";
        return null;
    }

    /**
     * Converts (or loads from the cache) one mod jar.
     * @param jar the mod as downloaded
     * @return the result; never null (problems become BLOCKED)
     */
    public ConvertedMod convert(File jar) {
        try {
            String key = sha256(jar).substring(0, 24) + "-" + mc + "-" + side + "-f" + FORMAT + "-" + shimKey;
            File out = new File(cacheDir, key + ".jar"), meta = new File(cacheDir, key + ".properties");
            cacheDir.mkdirs();
            // Several game instances can share one cache (and convert the same jar at once): one converter per entry at a
            // time, across processes (file lock) and threads (the lock object), and every file appears atomically.
            synchronized (("keystone-convert:" + key).intern()) {
                try (java.nio.channels.FileChannel ch = java.nio.channels.FileChannel.open(new File(cacheDir, key + ".lock").toPath(),
                        java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.WRITE);
                     java.nio.channels.FileLock lock = ch.lock()) {
                    ConvertedMod cached = meta.isFile() ? loadCached(jar, meta, out) : null;
                    if (cached != null) return gateCompatLayer(cached);
                    long t = System.currentTimeMillis();
                    ConvertedMod m;
                    try (ZipFile z = new ZipFile(jar)) { m = convert(jar, readAll(z), key, false, null); }
                    save(m, meta);
                    KeystoneLoader.log("Converted " + jar.getName() + " in " + (System.currentTimeMillis() - t) + " ms: " + m.summary());
                    return m;
                }
            }
        } catch (Throwable e) {
            ConvertedMod m = new ConvertedMod();
            m.loader = "unknown"; m.originalId = m.id = jar.getName(); m.name = jar.getName(); m.version = "?"; m.source = jar;
            m.status = ConvertedMod.Status.BLOCKED; m.reason = "conversion failed: " + e;
            KeystoneLoader.logError("Could not convert " + jar.getName() + ": " + e);
            return m;
        }
    }

    /**
     * Refuses Fabric/NeoForge mods on 26.x versions outside {@link CompatVersions#supported26Line}, including results
     * already in the conversion cache. The reason is {@link #compatLayerBlockedReason}.
     */
    private ConvertedMod gateCompatLayer(ConvertedMod m) {
        if ((m.status == ConvertedMod.Status.CONVERTED || m.status == ConvertedMod.Status.WARNINGS)
                && !CompatVersions.compatLayerSupported(m.loader, mc)) {
            m.status = ConvertedMod.Status.BLOCKED;
            m.reason = compatLayerBlockedReason(m.builtFor, mc);
        }
        return m;
    }

    /**
     * Why a converted Fabric/NeoForge mod is refused on a 26.x version Keystone does not convert (for example 26.5).
     * Mods whose declared range excludes the running version never reach this: {@code convert} blocks them first with
     * "built for Minecraft &lt;range&gt;".
     */
    static String compatLayerBlockedReason(String builtFor, String mc) {
        String range = builtFor == null ? "" : builtFor.trim();
        String tail = "on the 26 line, compatibility conversion supports Minecraft " + CompatVersions.supported26Line() + ".";
        if (range.isEmpty()) return "converted Fabric/NeoForge mods are not supported on Minecraft " + mc + " yet; " + tail;
        return "converted Fabric/NeoForge mods are not supported on Minecraft " + mc + " yet (declares Minecraft " + range + "); " + tail;
    }

    /**
     * Reads a cache entry. @return the cached result, or null when the entry is incomplete or damaged (a loadable mod
     * whose jar, or a nested jar or its metadata, is missing or unreadable), so the caller converts again
     */
    private ConvertedMod loadCached(File jar, File meta, File out) {
        try {
            Properties p = new Properties();
            try (InputStream in = new FileInputStream(meta)) { p.load(in); }
            ConvertedMod m = ConvertedMod.fromProperties(p, jar, out.isFile() ? out : null);
            loadNested(m, p, jar);
            if (!complete(m)) { KeystoneLoader.log("Conversion cache entry for " + jar.getName() + " is incomplete; converting again"); return null; }
            return m;
        } catch (Exception e) {
            KeystoneLoader.log("Conversion cache entry for " + jar.getName() + " is unreadable (" + e + "); converting again");
            return null;
        }
    }

    private static boolean complete(ConvertedMod m) {
        boolean loadable = m.status == ConvertedMod.Status.CONVERTED || m.status == ConvertedMod.Status.WARNINGS;
        if (loadable) {
            if (m.jar == null) return false;
            try (ZipFile z = new ZipFile(m.jar)) { if (z.getEntry("keystone.mod.json") == null) return false; } catch (IOException e) { return false; }
        }
        for (ConvertedMod n : m.nested) if (!complete(n)) return false;
        return true;
    }

    private void save(ConvertedMod m, File meta) throws IOException {
        meta.getParentFile().mkdirs();
        Properties p = m.toProperties();
        saveNested(m, p);
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        p.store(b, "Keystone conversion of " + m.source.getName());
        writeAtomic(meta, b.toByteArray());
    }

    /** Writes a cache file through a uniquely named temp file and an atomic rename, so readers never see a partial file. */
    static void writeAtomic(File target, byte[] data) throws IOException {
        target.getParentFile().mkdirs();
        java.nio.file.Path tmp = java.nio.file.Files.createTempFile(target.getParentFile().toPath(), target.getName() + ".", ".tmp");
        try {
            java.nio.file.Files.write(tmp, data);
            moveAtomic(tmp, target);
        } finally { java.nio.file.Files.deleteIfExists(tmp); }
    }

    private static void moveAtomic(java.nio.file.Path tmp, File target) throws IOException {
        try { java.nio.file.Files.move(tmp, target.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
        catch (java.nio.file.AtomicMoveNotSupportedException e) { java.nio.file.Files.move(tmp, target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
    }

    /** Writes m's nested jars' metadata (and theirs, so a library nested two levels deep survives a cached launch). */
    private void saveNested(ConvertedMod m, Properties p) throws IOException {
        for (int i = 0; i < m.nested.size(); i++) {
            ConvertedMod n = m.nested.get(i);
            p.setProperty("nested." + i, n.jar == null ? "" : n.jar.getName());
            File nm = new File(cacheDir, (n.jar == null ? m.id + "-nested-" + i : n.jar.getName().replace(".jar", "")) + ".properties");
            Properties np = n.toProperties();
            saveNested(n, np);
            ByteArrayOutputStream b = new ByteArrayOutputStream(); np.store(b, "nested in " + m.source.getName());
            writeAtomic(nm, b.toByteArray());
            p.setProperty("nestedMeta." + i, nm.getName());
        }
    }

    private void loadNested(ConvertedMod m, Properties p, File source) throws IOException { loadNested(m, p, source, 0); }

    private void loadNested(ConvertedMod m, Properties p, File source, int depth) throws IOException {
        if (depth > 8) return;
        for (int i = 0; p.getProperty("nestedMeta." + i) != null; i++) {
            Properties np = new Properties();
            try (InputStream in = new FileInputStream(new File(cacheDir, p.getProperty("nestedMeta." + i)))) { np.load(in); }
            String jn = p.getProperty("nested." + i, "");
            File nj = jn.isEmpty() ? null : new File(cacheDir, jn);
            ConvertedMod n = ConvertedMod.fromProperties(np, source, nj != null && nj.isFile() ? nj : null);
            loadNested(n, np, source, depth + 1);
            m.nested.add(n);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private ConvertedMod convert(File source, Map<String, byte[]> files, String key, boolean library, Set<String> bundle) throws IOException {
        if (bundle == null) bundle = bundleClasses(files, 0); // classes of this jar and every jar nested in it, at any depth
        ConvertedMod m = new ConvertedMod();
        m.source = source; m.library = library;
        m.loader = files.containsKey("fabric.mod.json") ? "fabric" : files.containsKey("META-INF/neoforge.mods.toml") ? "neoforge"
                : files.containsKey("META-INF/mods.toml") ? "forge" : "library";
        List<String> nestedJars = new ArrayList<String>();
        String mcRange = null;
        if (m.loader.equals("fabric")) mcRange = readFabric(m, files, nestedJars);
        else if (m.loader.equals("forge") || m.loader.equals("neoforge")) mcRange = readForge(m, files, nestedJars);
        else { m.originalId = source.getName().replace(".jar", ""); m.name = m.originalId; m.version = "library"; }
        m.id = sanitize(m.originalId);
        if (PROVIDED_IDS.contains(m.originalId)) { // e.g. the Fabric API jar: Keystone's own implementation answers for it
            m.status = ConvertedMod.Status.SKIPPED;
            m.reason = "provided by Keystone's compatibility layer; this jar is not loaded (see COMPAT.md for what is covered)";
            return m;
        }
        if (mcRange != null) {
            m.builtFor = mcRange;
            if (!CompatVersions.matches(m.loader, mcRange, mc) && sameMinor(mcRange, mc)) {
                m.warnings.add("Declares Minecraft " + mcRange + " (excludes " + mc + "); loaded anyway because it is published for this version family");
            } else if (!CompatVersions.matches(m.loader, mcRange, mc)) {
                m.status = ConvertedMod.Status.BLOCKED;
                m.reason = "built for Minecraft " + mcRange + ", but this is " + mc + ". Converted mods only run on the version they were made for.";
                return m;
            }
        }
        if (!CompatVersions.compatLayerSupported(m.loader, mc)) {
            m.status = ConvertedMod.Status.BLOCKED;
            m.reason = compatLayerBlockedReason(m.builtFor, mc);
            return m;
        }
        CompatPatches.apply(m);
        if (m.status == ConvertedMod.Status.BLOCKED || m.status == ConvertedMod.Status.SKIPPED) return m;

        // Pick the name translation.
        NameMap names = NameMap.identity();
        boolean obfGame = mc.startsWith("1.");
        if (m.loader.equals("fabric") && obfGame) names = intermediary.get();
        else if (m.loader.equals("forge")) {
            names = srg.get();
            if (names == null) { m.status = ConvertedMod.Status.BLOCKED; m.reason = "Forge mods are supported on 1.20.1 only"; return m; }
        } else if (m.loader.equals("neoforge") && mc.startsWith("1.20")) {
            m.status = ConvertedMod.Status.BLOCKED; m.reason = "NeoForge mods are supported on 1.21.1 and 26.x only; on " + mc + " use the Fabric or Forge build of the mod if there is one"; return m;
        }

        // Mod classes defined in this jar (they are not "missing" references).
        Set<String> own = new HashSet<String>();
        for (String n : files.keySet()) if (n.endsWith(".class")) own.add(n.substring(0, n.length() - 6));
        // A class supplied by a sibling jar nested in the same mod (Sodium ships the Fabric renderer, block view, fluid and
        // rendering-data APIs it uses) is loaded from that copy, so it is not a missing API.
        Set<String> known = new HashSet<String>(own); known.addAll(bundle);
        Analysis an = new Analysis(known);
        checkInjectedInterfaces(m, files);

        Map<String, byte[]> out = new LinkedHashMap<String, byte[]>();
        Set<String> refmaps = new HashSet<String>();
        for (String mx : m.mixins) {
            byte[] b = files.get(mx.split("@")[0]);
            if (b == null) { m.warnings.add("Mixin config " + mx + " is missing from the jar"); continue; }
            Object cfg = MiniJson.parse(new String(b, StandardCharsets.UTF_8));
            if (cfg instanceof Map) {
                Object rm = ((Map<String, Object>) cfg).get("refmap");
                if (rm instanceof String) refmaps.add((String) rm);
            }
        }
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            String n = e.getKey();
            byte[] b = e.getValue();
            if (n.startsWith("META-INF/") && (n.endsWith(".SF") || n.endsWith(".RSA") || n.endsWith(".DSA") || n.endsWith(".EC"))) continue;
            if (nestedJars.contains(n)) continue;
            if (n.equals("keystone.mod.json")) continue;
            if (n.endsWith(".class")) {
                if (n.startsWith("META-INF/versions/")) continue; // multi-release overlays: base classes win
                b = rewriteClass(b, names, m, an);
                String cn = n.substring(0, n.length() - 6);
                out.put(names.mapClass(cn) + ".class", b);
            } else if (refmaps.contains(n) || m.accessFiles.contains(n) || n.equals("META-INF/accesstransformer.cfg")) {
                String text = new String(b, StandardCharsets.UTF_8), mapped = names.mapString(text);
                if (names.hasForeignToken(mapped)) m.unmappable.add(n + ": names with no Mojang equivalent remain");
                out.put(n, mapped.getBytes(StandardCharsets.UTF_8));
                if (n.equals("META-INF/accesstransformer.cfg") && !m.accessFiles.contains(n)) m.accessFiles.add(n);
            } else out.put(n, b);
        }
        for (String mx : m.mixins) pruneMixins(mx.split("@")[0], out, own, names, m);
        if (!m.patchedTargets.isEmpty()) {
            m.status = ConvertedMod.Status.BLOCKED;
            m.reason = "its mixins change Minecraft code that only exists in " + (m.loader.equals("forge") ? "Forge" : "NeoForge") + "'s patched game (" + m.patchedTargets.iterator().next()
                    + (m.patchedTargets.size() > 1 ? " and " + (m.patchedTargets.size() - 1) + " more" : "") + "), which Keystone cannot provide";
            return m;
        }
        an.report(m, index);
        if (m.status == ConvertedMod.Status.BLOCKED) return m;
        if (!m.warnings.isEmpty() && m.status == ConvertedMod.Status.CONVERTED) m.status = ConvertedMod.Status.WARNINGS;

        // Nested jars: Fabric API modules and MixinExtras are provided by Keystone; others are converted alongside.
        int i = 0;
        for (String nj : nestedJars) {
            byte[] b = files.get(nj);
            if (b == null) continue;
            Map<String, byte[]> nf = readAll(b);
            String nid = nestedId(nf);
            if (nid != null && (PROVIDED_IDS.contains(nid) || nid.startsWith("mixinextras"))) continue;
            // A Fabric API module the layer does not cover at all (e.g. the renderer API) is converted and loaded from the mod's own copy.
            if (nid != null && nid.startsWith("fabric-") && providedByLayer(nf)) continue;
            if (nf.keySet().stream().anyMatch(x -> x.startsWith("com/llamalad7/mixinextras/"))) continue;
            ConvertedMod n = convert(source, nf, key + "-n" + (i++), true, bundle);
            if (n.originalId == null || n.originalId.endsWith(".jar")) n.originalId = nj.substring(nj.lastIndexOf('/') + 1);
            n.id = sanitize(n.originalId);
            m.nested.add(n);
        }

        // keystone.mod.json so the rest of Keystone (packs, Mods screen, handshake) treats it like any mod.
        Map<String, Object> km = new LinkedHashMap<String, Object>();
        km.put("schema", 1.0); km.put("id", m.id); km.put("version", m.version); km.put("name", m.name);
        if (!m.description.isEmpty()) km.put("description", m.description.length() > 300 ? m.description.substring(0, 300) : m.description);
        km.put("authors", new ArrayList<Object>(m.authors)); km.put("api", "*"); km.put("modules", new ArrayList<Object>(Collections.singletonList("core")));
        km.put("origin", m.loader.equals("library") ? "fabric" : m.loader); km.put("mcVersion", mc);
        if (m.icon != null && out.containsKey(m.icon)) km.put("icon", m.icon);
        Map<String, Object> deps = new LinkedHashMap<String, Object>();
        for (String d : m.depends) deps.put(sanitize(d), "*");
        if (!deps.isEmpty()) km.put("depends", deps);
        List<Object> provides = new ArrayList<Object>();
        for (String pr : m.provides) provides.add(sanitize(pr));
        if (!provides.isEmpty()) km.put("provides", provides);
        out.put("keystone.mod.json", MiniJson.write(km).getBytes(StandardCharsets.UTF_8));
        Properties p = m.toProperties();
        ByteArrayOutputStream pb = new ByteArrayOutputStream(); p.store(pb, "Keystone conversion");
        out.put("META-INF/keystone-compat.properties", pb.toByteArray());

        File target = new File(cacheDir, key + ".jar");
        writeJar(out, target);
        m.jar = target;
        return m;
    }

    // ---- metadata ---------------------------------------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private String readFabric(ConvertedMod m, Map<String, byte[]> files, List<String> nestedJars) {
        Map<String, Object> j = (Map<String, Object>) MiniJson.parse(new String(files.get("fabric.mod.json"), StandardCharsets.UTF_8));
        m.originalId = str(j.get("id"), "unknown"); m.name = str(j.get("name"), m.originalId); m.version = str(j.get("version"), "0");
        m.description = str(j.get("description"), "");
        Object icon = j.get("icon");
        if (icon instanceof String) m.icon = (String) icon;
        else if (icon instanceof Map && !((Map<?, ?>) icon).isEmpty()) m.icon = String.valueOf(((Map<?, ?>) icon).values().iterator().next());
        if (j.get("authors") instanceof List) for (Object a : (List<Object>) j.get("authors")) m.authors.add(a instanceof Map ? str(((Map<?, ?>) a).get("name"), "?") : String.valueOf(a));
        String env = str(j.get("environment"), "*");
        if (env.equals("client") && side.equals("server")) { m.status = ConvertedMod.Status.SKIPPED; m.reason = "client-only mod"; }
        if (env.equals("server") && side.equals("client")) { m.status = ConvertedMod.Status.SKIPPED; m.reason = "server-only mod"; }
        Object eps = j.get("entrypoints");
        if (eps instanceof Map) for (Map.Entry<String, Object> e : ((Map<String, Object>) eps).entrySet()) {
            if (!(e.getValue() instanceof List)) continue;
            for (Object o : (List<Object>) e.getValue()) {
                String value = o instanceof Map ? str(((Map<?, ?>) o).get("value"), "") : String.valueOf(o);
                String adapter = o instanceof Map ? str(((Map<?, ?>) o).get("adapter"), "default") : "default";
                if (!adapter.equals("default")) {
                    if (e.getKey().equals("main") || e.getKey().equals("client") || e.getKey().equals("server")) {
                        m.status = ConvertedMod.Status.BLOCKED; m.reason = "uses the '" + adapter + "' language adapter (e.g. Kotlin), which Keystone doesn't provide";
                    }
                    continue;
                }
                m.addEntry(e.getKey(), value);
            }
        }
        Object mixins = j.get("mixins");
        if (mixins instanceof List) for (Object o : (List<Object>) mixins) {
            if (o instanceof String) m.mixins.add((String) o);
            else if (o instanceof Map) {
                String c = str(((Map<?, ?>) o).get("config"), null), e = str(((Map<?, ?>) o).get("environment"), "*");
                if (c != null) m.mixins.add(e.equals("*") ? c : c + "@" + e);
            }
        }
        if (j.get("accessWidener") instanceof String) m.accessFiles.add((String) j.get("accessWidener"));
        if (j.get("jars") instanceof List) for (Object o : (List<Object>) j.get("jars")) if (o instanceof Map) nestedJars.add(str(((Map<?, ?>) o).get("file"), ""));
        if (j.get("provides") instanceof List) for (Object o : (List<Object>) j.get("provides")) if (o instanceof String) m.provides.add((String) o);
        String mcRange = null;
        if (j.get("depends") instanceof Map) for (Map.Entry<String, Object> e : ((Map<String, Object>) j.get("depends")).entrySet()) {
            String id = e.getKey(); Object v = e.getValue();
            String range = v instanceof List ? join((List<Object>) v) : String.valueOf(v);
            if (id.equals("minecraft")) mcRange = range;
            else if (!PROVIDED_IDS.contains(id) && !id.startsWith("fabric-")) m.depends.add(id);
        }
        Object inj = j.get("custom") instanceof Map ? ((Map<?, ?>) j.get("custom")).get("loom:injected_interfaces") : null;
        if (inj instanceof Map) for (Map.Entry<?, ?> e : ((Map<?, ?>) inj).entrySet()) {
            List<String> ifaces = new ArrayList<String>();
            if (e.getValue() instanceof List) for (Object o : (List<?>) e.getValue()) ifaces.add(String.valueOf(o).replace('.', '/'));
            m.injectedInterfaces.put(String.valueOf(e.getKey()).replace('.', '/'), ifaces);
        }
        return mcRange;
    }

    @SuppressWarnings("unchecked")
    private String readForge(ConvertedMod m, Map<String, byte[]> files, List<String> nestedJars) throws IOException {
        String tomlName = m.loader.equals("neoforge") ? "META-INF/neoforge.mods.toml" : "META-INF/mods.toml";
        Map<String, Object> t = MiniToml.parse(new String(files.get(tomlName), StandardCharsets.UTF_8));
        Object mods = t.get("mods");
        Map<String, Object> first = mods instanceof List && !((List<?>) mods).isEmpty() ? (Map<String, Object>) ((List<?>) mods).get(0) : new HashMap<String, Object>();
        String implVersion = null;
        byte[] mf = files.get("META-INF/MANIFEST.MF");
        Manifest manifest = mf == null ? null : new Manifest(new ByteArrayInputStream(mf));
        if (manifest != null) implVersion = manifest.getMainAttributes().getValue("Implementation-Version");
        m.originalId = str(first.get("modId"), "unknown");
        m.version = str(first.get("version"), "0");
        if (m.version.contains("${")) m.version = implVersion != null ? implVersion : "0";
        m.name = str(first.get("displayName"), m.originalId);
        m.description = str(first.get("description"), "").trim();
        if (first.get("authors") != null) m.authors.add(String.valueOf(first.get("authors")));
        if (first.get("logoFile") != null) m.icon = String.valueOf(first.get("logoFile"));
        // Other mods in the same jar get their own @Mod classes; ids are found by scanning annotations.
        if (manifest != null) {
            String mc = manifest.getMainAttributes().getValue("MixinConfigs");
            if (mc != null) for (String c : mc.split(",")) if (!c.trim().isEmpty()) m.mixins.add(c.trim());
        }
        if (t.get("mixins") instanceof List) for (Object o : (List<Object>) t.get("mixins")) if (o instanceof Map && ((Map<?, ?>) o).get("config") != null) m.mixins.add(String.valueOf(((Map<?, ?>) o).get("config")));
        if (t.get("accessTransformers") instanceof List) for (Object o : (List<Object>) t.get("accessTransformers")) if (o instanceof Map && ((Map<?, ?>) o).get("file") != null) m.accessFiles.add(String.valueOf(((Map<?, ?>) o).get("file")));
        for (String n : files.keySet()) if (n.startsWith("META-INF/jarjar/") && n.endsWith(".jar")) nestedJars.add(n);
        String mcRange = null;
        Object deps = t.get("dependencies");
        if (deps instanceof Map) for (Object list : ((Map<String, Object>) deps).values()) {
            if (!(list instanceof List)) continue;
            for (Object o : (List<Object>) list) {
                if (!(o instanceof Map)) continue;
                Map<String, Object> d = (Map<String, Object>) o;
                String id = str(d.get("modId"), "");
                boolean required = Boolean.TRUE.equals(d.get("mandatory")) || "required".equals(d.get("type")) || (d.get("mandatory") == null && d.get("type") == null);
                if (id.equals("minecraft")) mcRange = str(d.get("versionRange"), null);
                else if (required && !PROVIDED_IDS.contains(id) && !id.equals(m.originalId)) m.depends.add(id);
            }
        }
        // @Mod classes and @EventBusSubscriber classes come from bytecode annotations.
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().endsWith(".class") || e.getKey().startsWith("META-INF/")) continue;
            ClassNode cn = new ClassNode();
            new ClassReader(e.getValue()).accept(cn, ClassReader.SKIP_CODE);
            if (cn.visibleAnnotations == null) continue;
            for (AnnotationNode a : cn.visibleAnnotations) {
                if (a.desc.endsWith("/fml/common/Mod;")) m.addEntry("mod", cn.name.replace('/', '.') + "=" + annValue(a, "value", m.originalId) + "|" + enumList(a, "dist"));
                if (a.desc.endsWith("/fml/common/Mod$EventBusSubscriber;") || a.desc.endsWith("/fml/common/EventBusSubscriber;")) {
                    m.addEntry("subscriber", cn.name.replace('/', '.') + "|" + enumValue(a, "bus", "GAME") + "|" + enumList(a, "value"));
                }
            }
        }
        return mcRange;
    }

    /** @return whether the range's lower bound is a release of the same x.y family (e.g. [1.21,1.21.1) for 1.21.1) */
    static boolean sameMinor(String range, String mc) {
        java.util.regex.Matcher r = java.util.regex.Pattern.compile("(\\d+\\.\\d+)").matcher(range);
        java.util.regex.Matcher v = java.util.regex.Pattern.compile("^(\\d+\\.\\d+)").matcher(mc);
        return r.find() && v.find() && r.group(1).equals(v.group(1)) && range.trim().endsWith(mc + ")");
    }

    private static String annValue(AnnotationNode a, String key, String def) {
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return String.valueOf(a.values.get(i + 1));
        return def;
    }
    private static String enumValue(AnnotationNode a, String key, String def) {
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2)
            if (key.equals(a.values.get(i)) && a.values.get(i + 1) instanceof String[]) return ((String[]) a.values.get(i + 1))[1];
        return def;
    }
    @SuppressWarnings("unchecked")
    private static String enumList(AnnotationNode a, String key) {
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2)
            if (key.equals(a.values.get(i)) && a.values.get(i + 1) instanceof List) {
                StringBuilder b = new StringBuilder();
                for (Object o : (List<Object>) a.values.get(i + 1)) if (o instanceof String[]) b.append(b.length() == 0 ? "" : ",").append(((String[]) o)[1]);
                return b.toString();
            }
        return "CLIENT,DEDICATED_SERVER";
    }

    @SuppressWarnings("unchecked")
    private static String nestedId(Map<String, byte[]> files) {
        try {
            if (files.containsKey("fabric.mod.json")) return str(((Map<String, Object>) MiniJson.parse(new String(files.get("fabric.mod.json"), StandardCharsets.UTF_8))).get("id"), null);
        } catch (RuntimeException ignored) { }
        return null;
    }

    /** @return true if the compatibility layer covers this Fabric API module (defines any of its API classes, or it has none) */
    /** Class names (internal form) defined in {@code files} and in the jars nested in it. */
    private static Set<String> bundleClasses(Map<String, byte[]> files, int depth) throws IOException {
        Set<String> s = new HashSet<String>();
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            String n = e.getKey();
            if (n.endsWith(".class") && !n.startsWith("META-INF/")) s.add(n.substring(0, n.length() - 6));
            else if (depth < 3 && n.startsWith("META-INF/jars/") && n.endsWith(".jar")) s.addAll(bundleClasses(readAll(e.getValue()), depth + 1));
        }
        return s;
    }

    /**
     * Loom interface injection is compile-time only: at run time a Fabric jar adds the interface through one of its own
     * mixins ({@code @Mixin(BlockGetter.class) interface BlockViewMixin extends FabricBlockView}). Those mixins are applied
     * as usual, so only an injected interface that no mixin in the jar implements is reported.
     */
    static void checkInjectedInterfaces(ConvertedMod m, Map<String, byte[]> files) {
        if (m.injectedInterfaces.isEmpty()) return;
        Map<String, Set<String>> added = new HashMap<String, Set<String>>(); // target -> interfaces added by a mixin
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().endsWith(".class") || e.getKey().startsWith("META-INF/")) continue;
            ClassNode cn = new ClassNode();
            try { new ClassReader(e.getValue()).accept(cn, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES); } catch (RuntimeException ex) { continue; }
            if (cn.interfaces == null || cn.interfaces.isEmpty()) continue;
            List<AnnotationNode> anns = new ArrayList<AnnotationNode>();
            if (cn.invisibleAnnotations != null) anns.addAll(cn.invisibleAnnotations);
            if (cn.visibleAnnotations != null) anns.addAll(cn.visibleAnnotations);
            for (AnnotationNode a : anns) {
                if (!"Lorg/spongepowered/asm/mixin/Mixin;".equals(a.desc) || a.values == null) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    Object v = a.values.get(i + 1);
                    if (!(v instanceof List)) continue;
                    for (Object t : (List<?>) v) {
                        String target = t instanceof Type ? ((Type) t).getInternalName() : String.valueOf(t).replace('.', '/');
                        Set<String> s = added.get(target); if (s == null) added.put(target, s = new HashSet<String>());
                        s.addAll(cn.interfaces);
                    }
                }
            }
        }
        List<String> missing = new ArrayList<String>();
        for (Map.Entry<String, List<String>> e : m.injectedInterfaces.entrySet())
            for (String i : e.getValue()) { Set<String> s = added.get(e.getKey()); if (s == null || !s.contains(i)) missing.add(i.substring(i.lastIndexOf('/') + 1) + " on " + e.getKey()); }
        if (!missing.isEmpty())
            m.warnings.add("Uses Loom interface injection with no mixin adding the interface at run time (" + String.join(", ", missing) + "); calls to its methods on Minecraft objects will fail");
    }

    private boolean providedByLayer(Map<String, byte[]> files) {
        boolean api = false;
        for (String f : files.keySet())
            if (f.startsWith("net/fabricmc/fabric/api/") && f.endsWith(".class")) { api = true; if (index.hasClass(f.substring(0, f.length() - 6))) return true; }
        return !api;
    }

    // ---- bytecode ---------------------------------------------------------------------------------------------------

    private byte[] rewriteClass(byte[] b, NameMap names, ConvertedMod m, Analysis an) {
        if (m.loader.equals("neoforge")) {
            ClassNode pre = new ClassNode();
            new ClassReader(b).accept(pre, 0);
            PatchedMembers.apply(pre);
            ClassWriter pw = new ClassWriter(0);
            pre.accept(pw);
            b = pw.toByteArray();
        }
        ClassReader cr = new ClassReader(b);
        ClassNode node = new ClassNode();
        Remapper r = new Remapper() {
            @Override public String map(String internalName) { return names.mapClass(internalName); }
            @Override public String mapMethodName(String owner, String name, String desc) { return names.mapMember(name); }
            @Override public String mapFieldName(String owner, String name, String desc) { return names.mapMember(name); }
            @Override public String mapRecordComponentName(String owner, String name, String desc) { return names.mapMember(name); }
            @Override public String mapInvokeDynamicMethodName(String name, String desc) { return names.mapMember(name); }
            @Override public Object mapValue(Object v) { return v instanceof String ? names.mapString((String) v) : super.mapValue(v); }
        };
        cr.accept(new ClassRemapper(node, r) {
            @Override protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor av) {
                return new AnnotationVisitor(Opcodes.ASM9, super.createAnnotationRemapper(descriptor, av)) {
                    @Override public void visit(String name, Object value) { super.visit(name, value instanceof String ? names.mapString((String) value) : value); }
                    @Override public AnnotationVisitor visitArray(String name) { return "method".equals(name) && descriptor != null && descriptor.startsWith("Lorg/spongepowered/") ? selectors(super.visitArray(name)) : wrap(super.visitArray(name)); }
                    @Override public AnnotationVisitor visitAnnotation(String name, String d) { return wrap(super.visitAnnotation(name, d)); }
                    private AnnotationVisitor selectors(AnnotationVisitor inner) {
                        return new AnnotationVisitor(Opcodes.ASM9, inner) {
                            @Override public void visit(String n, Object v) { super.visit(n, v instanceof String ? names.mapSelector((String) v) : v); }
                        };
                    }
                    private AnnotationVisitor wrap(AnnotationVisitor inner) {
                        return new AnnotationVisitor(Opcodes.ASM9, inner) {
                            @Override public void visit(String n, Object v) { super.visit(n, v instanceof String ? names.mapString((String) v) : v); }
                            @Override public AnnotationVisitor visitArray(String n) { return wrap(super.visitArray(n)); }
                            @Override public AnnotationVisitor visitAnnotation(String n, String d) { return wrap(super.visitAnnotation(n, d)); }
                        };
                    }
                };
            }
            @Override protected MethodVisitor createMethodRemapper(MethodVisitor mv) {
                return new org.objectweb.asm.commons.MethodRemapper(Opcodes.ASM9, mv, remapper) {
                    @Override protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor av) {
                        AnnotationVisitor base = super.createAnnotationRemapper(descriptor, av);
                        if (descriptor == null || !descriptor.startsWith("Lorg/spongepowered/") && !descriptor.startsWith("Lcom/llamalad7/mixinextras/")) return base;
                        return new AnnotationVisitor(Opcodes.ASM9, base) {
                            @Override public AnnotationVisitor visitArray(String name) {
                                AnnotationVisitor in = super.visitArray(name);
                                if (!"method".equals(name)) return in;
                                return new AnnotationVisitor(Opcodes.ASM9, in) {
                                    @Override public void visit(String n, Object v) { super.visit(n, v instanceof String ? names.selectorWithDesc((String) v) : v); }
                                };
                            }
                        };
                    }
                };
            }
        }, 0);
        for (MethodNode mn : node.methods) { implicitTarget(mn, mn.invisibleAnnotations, names); implicitTarget(mn, mn.visibleAnnotations, names); }
        if (m.loader.equals("forge") || m.loader.equals("neoforge")) { EventBusRewrite.apply(node); EventBusRewrite.serializableLambdas(node); }
        an.scan(node, names);
        ClassWriter cw = new ClassWriter(0);
        node.accept(cw);
        return cw.toByteArray();
    }

    /**
     * An {@code @Accessor}/{@code @Invoker} without a value names its target through the method name
     * ({@code getField_17086}); spell the mapped target out so it still resolves after remapping.
     */
    private static void implicitTarget(MethodNode mn, List<AnnotationNode> anns, NameMap names) {
        if (anns == null) return;
        for (AnnotationNode a : anns) {
            boolean acc = a.desc.equals("Lorg/spongepowered/asm/mixin/gen/Accessor;"), inv = a.desc.equals("Lorg/spongepowered/asm/mixin/gen/Invoker;");
            if (!acc && !inv || a.values != null && a.values.contains("value")) continue;
            java.util.regex.Matcher mt = java.util.regex.Pattern.compile(acc ? "^(?:get|set|is)(.+)$" : "^(?:call|invoke|new|create)(.+)$").matcher(mn.name);
            if (!mt.matches()) continue;
            String target = Character.toLowerCase(mt.group(1).charAt(0)) + mt.group(1).substring(1);
            String mapped = names.mapMember(target);
            if (mapped.equals(target)) continue;
            if (a.values == null) a.values = new ArrayList<Object>();
            a.values.add("value"); a.values.add(mapped);
        }
    }

    /** Collects references and reports those that neither the game nor the compatibility layer provides. */
    static final class Analysis {
        final Set<String> own; final Map<String, Set<String>> members = new TreeMap<String, Set<String>>(); final Set<String> classes = new TreeSet<String>();
        final Set<String> foreign = new TreeSet<String>();
        Analysis(Set<String> own) { this.own = own; }

        void scan(ClassNode n, NameMap names) {
            type(n.superName); if (n.interfaces != null) for (String i : n.interfaces) type(i);
            for (MethodNode mn : n.methods) {
                desc(mn.desc);
                if (mn.instructions == null) continue;
                for (AbstractInsnNode in : mn.instructions) {
                    if (in instanceof MethodInsnNode) { MethodInsnNode x = (MethodInsnNode) in; member(x.owner, x.name + x.desc); desc(x.desc); }
                    else if (in instanceof FieldInsnNode) { FieldInsnNode x = (FieldInsnNode) in; member(x.owner, x.name + ":" + x.desc); desc(x.desc); }
                    else if (in instanceof TypeInsnNode) type(((TypeInsnNode) in).desc);
                    else if (in instanceof LdcInsnNode && ((LdcInsnNode) in).cst instanceof String && names.hasForeignToken((String) ((LdcInsnNode) in).cst)) foreign.add(n.name + ": \"" + ((LdcInsnNode) in).cst + "\"");
                }
            }
            for (FieldNode f : n.fields) desc(f.desc);
        }

        private void desc(String d) { for (Type t : Type.getArgumentTypes(d.startsWith("(") ? d : "(" + d + ")V")) cls(t); if (d.startsWith("(")) cls(Type.getReturnType(d)); }
        private void cls(Type t) { while (t.getSort() == Type.ARRAY) t = t.getElementType(); if (t.getSort() == Type.OBJECT) type(t.getInternalName()); }
        private void type(String n) { if (n == null) return; if (n.startsWith("[")) { cls(Type.getType(n)); return; } if (!own.contains(n) && interesting(n)) classes.add(n); }
        private void member(String owner, String m) {
            if (owner.startsWith("[")) return;
            type(owner);
            if (own.contains(owner) || !interesting(owner)) return;
            Set<String> s = members.get(owner); if (s == null) members.put(owner, s = new TreeSet<String>()); s.add(m);
        }
        /** Libraries Forge/NeoForge put on the game classpath that Keystone does not ship. */
        static final String[] LOADER_LIBS = {"com/electronwill/nightconfig/", "cpw/mods/", "net/minecraftforge/fml/loading/moddiscovery/", "org/spongepowered/configurate/"};
        final Set<String> missingLibs = new TreeSet<String>();
        private static boolean interesting(String n) { if (n.startsWith("net/minecraft/") || n.startsWith("com/mojang/")) return true; for (String p : LOADER_LIBS) if (n.startsWith(p)) return true; for (String p : SHIM_PREFIXES) if (n.startsWith(p)) return true; return false; }

        void report(ConvertedMod m, CompatIndex idx) {
            Set<String> missingApi = new TreeSet<String>();
            for (String c : classes) {
                if (idx.hasClass(c)) continue;
                boolean lib = false; for (String p : LOADER_LIBS) if (c.startsWith(p) && !c.startsWith("net/")) lib = true;
                if (lib && ModConverter.class.getClassLoader().getResource(c + ".class") != null) continue;
                if (lib) { missingLibs.add(c.replace('/', '.')); continue; }
                boolean shim = false; for (String p : SHIM_PREFIXES) if (c.startsWith(p)) shim = true;
                if (shim) missingApi.add(c.replace('/', '.'));
                else m.unmappable.add("class " + c.replace('/', '.') + " (not in Minecraft " + idx.mcVersion + ")");
            }
            for (Map.Entry<String, Set<String>> e : members.entrySet()) {
                if (!idx.hasClass(e.getKey())) continue;
                for (String mem : e.getValue()) if (!idx.hasMember(e.getKey(), mem)) {
                    boolean shim = false; for (String p : SHIM_PREFIXES) if (e.getKey().startsWith(p)) shim = true;
                    String what = e.getKey().replace('/', '.') + "." + mem.replaceAll("[:(].*", "");
                    if (shim) missingApi.add(what); else m.unmappable.add("member " + what);
                }
            }
            for (String f : foreign) m.unmappable.add("string " + f);
            if (!missingApi.isEmpty()) {
                StringBuilder b = new StringBuilder();
                int n = 0;
                for (String s : missingApi) { if (n++ < 6) b.append(n == 1 ? "" : ", ").append(s.replaceFirst("^net\\.(fabricmc\\.fabric\\.api|fabricmc|neoforged|minecraftforge)\\.", "")); }
                if (missingApi.size() > 6) b.append(", ... (").append(missingApi.size() - 6).append(" more)");
                m.warnings.add("Uses " + missingApi.size() + " " + m.loader + " API element(s) Keystone doesn't provide yet: " + b);
                for (String s : missingApi) m.unmappable.add("api " + s);
            }
            if (!missingLibs.isEmpty() && !m.loader.equals("fabric")) {
                m.status = ConvertedMod.Status.BLOCKED;
                m.reason = "it uses " + missingLibs.iterator().next() + (missingLibs.size() > 1 ? " and " + (missingLibs.size() - 1) + " more" : "") + " from a library " + (m.loader.equals("forge") ? "Forge" : "NeoForge") + " ships and Keystone does not";
            }
            int game = 0; for (String u : m.unmappable) if (!u.startsWith("api ")) game++;
            if (game > 0) m.warnings.add(game + " Minecraft reference(s) could not be resolved (see the compat report)");
        }
    }

    // ---- io ---------------------------------------------------------------------------------------------------------

    /** Drops mixins whose target classes exist nowhere (e.g. Fabric API internals), so the rest of the mod still loads. */
    @SuppressWarnings("unchecked")
    private void pruneMixins(String cfgName, Map<String, byte[]> out, Set<String> own, NameMap names, ConvertedMod m) {
        byte[] b = out.get(cfgName);
        if (b == null || index == null) return;
        Object parsed = MiniJson.parse(new String(b, StandardCharsets.UTF_8));
        if (!(parsed instanceof Map)) return;
        Map<String, Object> cfg = (Map<String, Object>) parsed;
        String pkg = cfg.get("package") instanceof String ? ((String) cfg.get("package")).replace('.', '/') + "/" : "";
        boolean changed = false, refmapDirty = false;
        Map<String, Object> refmapRoot = null;
        Map<String, Object> refmap = Collections.emptyMap();
        if (cfg.get("refmap") instanceof String && out.get(cfg.get("refmap")) != null) {
            Object r = MiniJson.parse(new String(out.get(cfg.get("refmap")), StandardCharsets.UTF_8));
            if (r instanceof Map && ((Map<String, Object>) r).get("mappings") instanceof Map) {
                refmapRoot = (Map<String, Object>) r;
                refmap = (Map<String, Object>) refmapRoot.get("mappings");
            }
        }
        for (String list : new String[]{"mixins", "client", "server"}) {
            if (!(cfg.get(list) instanceof List) || list.equals(side.equals("server") ? "client" : "server")) continue; // the other side's list never applies
            List<Object> keep = new ArrayList<Object>();
            for (Object o : (List<Object>) cfg.get(list)) {
                String classPath = o instanceof String ? pkg + ((String) o).replace('.', '/') + ".class" : null;
                String missing = classPath != null ? missingTarget(out.get(classPath), own, names) : null;
                if (missing == null && classPath != null && !m.loader.equals("fabric")) {
                    Map<String, Object> refs = Collections.emptyMap();
                    byte[] raw = out.get(classPath);
                    if (raw != null) {
                        ClassNode peek = new ClassNode();
                        new ClassReader(raw).accept(peek, ClassReader.SKIP_CODE);
                        if (refmap.get(peek.name) instanceof Map) refs = (Map<String, Object>) refmap.get(peek.name);
                    }
                    PatchedMixinRetarget.Result retargeted = PatchedMixinRetarget.rewrite(raw, index, names, refs, String.valueOf(o));
                    if (retargeted != null) {
                        out.put(classPath, retargeted.bytes);
                        m.warnings.addAll(retargeted.warnings);
                        if (retargeted.refmapChanged) refmapDirty = true;
                    }
                }
                String patched = missing == null && classPath != null && !m.loader.equals("fabric") ? patchedTarget(out.get(classPath), own, names, refmap) : null;
                if (patched != null && patched.startsWith("~")) { changed = true; m.warnings.add("Mixin " + o + " skipped: it hooks a lambda (" + patched.substring(1) + ") that is numbered differently in this game build"); continue; }
                // a mixin into code only the patched game has is dropped on its own: the rest of the mod still runs (partial)
                if (patched != null && patched.startsWith("!")) { m.patchedTargets.add(patched.substring(1)); keep.add(o); continue; }
                if (patched != null) { changed = true; m.warnings.add("Mixin " + o + " skipped: it changes " + patched + ", which only exists in the patched game; the feature it adds will be missing"); continue; }
                if (missing == null) keep.add(o);
                else { changed = true; m.warnings.add("Mixin " + o + " skipped: its target " + missing.replace('/', '.') + " is not available under Keystone"); }
            }
            cfg.put(list, keep);
        }
        if (changed) out.put(cfgName, MiniJson.write(cfg).getBytes(StandardCharsets.UTF_8));
        if (refmapDirty && refmapRoot != null && cfg.get("refmap") instanceof String)
            out.put((String) cfg.get("refmap"), MiniJson.write(refmapRoot).getBytes(StandardCharsets.UTF_8));
    }

    private String missingTarget(byte[] cls, Set<String> own, NameMap names) {
        if (cls == null) return null;
        final List<String> targets = new ArrayList<String>();
        new org.objectweb.asm.ClassReader(cls).accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9) {
            @Override public org.objectweb.asm.AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                if (!desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return null;
                return new org.objectweb.asm.AnnotationVisitor(org.objectweb.asm.Opcodes.ASM9) {
                    @Override public org.objectweb.asm.AnnotationVisitor visitArray(String name) {
                        return new org.objectweb.asm.AnnotationVisitor(org.objectweb.asm.Opcodes.ASM9) {
                            @Override public void visit(String n, Object v) {
                                if (v instanceof org.objectweb.asm.Type) targets.add(((org.objectweb.asm.Type) v).getInternalName());
                                else if (v instanceof String) targets.add(names.mapClass(((String) v).replace('.', '/')));
                            }
                        };
                    }
                };
            }
        }, org.objectweb.asm.ClassReader.SKIP_CODE);
        for (String t : targets) if (!own.contains(t) && !index.hasClass(t)) return t;
        return null;
    }

    private static final Set<String> INJECTORS = new HashSet<String>(Arrays.asList("Inject", "Redirect", "ModifyArg", "ModifyArgs", "ModifyVariable", "ModifyConstant",
            "WrapOperation", "WrapWithCondition", "ModifyExpressionValue", "ModifyReturnValue", "ModifyReceiver", "WrapMethod"));

    /** @return "Owner.method" for the first injector whose target methods exist in none of the mixin's (game) targets, else null */
    @SuppressWarnings("unchecked")
    private String patchedTarget(byte[] cls, Set<String> own, NameMap names, Map<String, Object> refmap) {
        if (cls == null || index == null) return null;
        ClassNode cn = new ClassNode();
        new ClassReader(cls).accept(cn, ClassReader.SKIP_CODE);
        List<String> targets = new ArrayList<String>();
        if (cn.invisibleAnnotations != null) for (AnnotationNode a : cn.invisibleAnnotations) if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") && a.values != null)
            for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i + 1) instanceof List) for (Object v : (List<?>) a.values.get(i + 1)) {
                if (v instanceof Type) targets.add(((Type) v).getInternalName());
                else if (v instanceof String) targets.add(names.mapClass(((String) v).replace('.', '/')));
            }
        for (String t : targets) if (own.contains(t) || !index.hasClass(t) || !t.startsWith("net/minecraft/") && !t.startsWith("com/mojang/")) return null;
        if (targets.isEmpty()) return null;
        Map<String, Object> refs = refmap.get(cn.name) instanceof Map ? (Map<String, Object>) refmap.get(cn.name) : Collections.<String, Object>emptyMap();
        for (MethodNode mn : cn.methods) {
            List<AnnotationNode> anns = new ArrayList<AnnotationNode>();
            if (mn.visibleAnnotations != null) anns.addAll(mn.visibleAnnotations);
            if (mn.invisibleAnnotations != null) anns.addAll(mn.invisibleAnnotations);
            for (AnnotationNode a : anns) {
                String simple = a.desc.substring(a.desc.lastIndexOf('/') + 1, a.desc.length() - 1);
                if ((simple.equals("Accessor") || simple.equals("Invoker")) && a.desc.startsWith("Lorg/spongepowered/")) {
                    // the mod's own code calls accessors, so one into patched-only code blocks the whole mod ("!")
                    String v = null;
                    if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) if ("value".equals(a.values.get(i))) v = String.valueOf(a.values.get(i + 1));
                    if (v == null) v = mn.name.replaceFirst("^(get|set|is|call|invoke)", "");
                    if (v.isEmpty() || v.contains("/")) continue;
                    if (refs.get(v) instanceof String) continue; // remapped by the refmap: judged elsewhere
                    boolean found = false;
                    for (String t : targets) {
                        String lc = Character.toLowerCase(v.charAt(0)) + v.substring(1);
                        if (simple.equals("Invoker") ? index.declaresMethod(t, v) || index.declaresMethod(t, lc) : index.hasMember(t, v + ":" + (mn.desc.endsWith(")V") ? Type.getArgumentTypes(mn.desc)[0].getDescriptor() : Type.getReturnType(mn.desc).getDescriptor()), true)
                            || index.hasMember(t, lc + ":" + (mn.desc.endsWith(")V") ? Type.getArgumentTypes(mn.desc)[0].getDescriptor() : Type.getReturnType(mn.desc).getDescriptor()), true)) found = true;
                    }
                    if (!found) return "!" + targets.get(0).substring(targets.get(0).lastIndexOf('/') + 1) + "." + v;
                    continue;
                }
                if (!INJECTORS.contains(simple) || a.values == null) continue;
                List<String> methods = new ArrayList<String>(); boolean optional = false;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    Object k = a.values.get(i), v = a.values.get(i + 1);
                    if ("method".equals(k) && v instanceof List) for (Object o : (List<?>) v) methods.add(String.valueOf(o));
                    if ("require".equals(k) && Integer.valueOf(0).equals(v)) optional = true;
                }
                if (optional || methods.isEmpty()) continue;
                boolean any = false, onlyLambdas = true;
                for (String spec : methods) {
                    if (refs.get(spec) instanceof String) spec = (String) refs.get(spec);
                    String n = spec.startsWith("L") && spec.contains(";") ? spec.substring(spec.indexOf(';') + 1) : spec;
                    if (n.matches("(method|field|comp)_\\d+.*")) continue; // intermediary name (multi-loader jars): judged by the other names
                    if (!n.startsWith("lambda$")) onlyLambdas = false;
                    n = n.replaceAll("^\\s+|\\s+$", "");
                    String full = n.matches("[\\w$]+\\(.*") ? n : null; // name plus exact descriptor
                    n = n.replaceAll("[(:].*", "");
                    if (n.isEmpty() || n.contains("*") || n.startsWith("<") || n.contains("/")) { any = true; break; }
                    for (String t : targets) if (index.declaresMethod(t, full != null ? full : n)) { any = true; break; }
                    if (any) break;
                }
                if (!any && onlyLambdas && methods.toString().contains("lambda$")) // lambda numbering differs between builds: drop just this mixin
                    return "~" + targets.get(0).substring(targets.get(0).lastIndexOf('/') + 1) + "." + methods.get(0).replaceAll("[(:].*", "");
                if (!any && onlyLambdas) continue;
                if (!any) return targets.get(0).substring(targets.get(0).lastIndexOf('/') + 1) + "." + methods.get(0).replaceAll("[(:].*", "");
                // the method exists, but the call it hooks may be one only the patched game makes (e.g. NeoForge wraps a decoder)
                String call = invokeTarget(a, refs);
                if (call != null && !call.contains("*")) {
                    boolean seen = false, known = false;
                    for (String spec : methods) {
                        if (refs.get(spec) instanceof String) spec = (String) refs.get(spec);
                        String n = spec.startsWith("L") && spec.contains(";") ? spec.substring(spec.indexOf(';') + 1) : spec;
                        n = n.trim();
                        if (n.contains("*") || n.startsWith("<") || n.matches("(method|field|comp)_\\d+.*")) { seen = true; break; }
                        for (String t : targets) {
                            Boolean r = index.invokes(t, n.matches("[\\w$]+\\(.*") ? n : n.replaceAll("[(:].*", ""), call);
                            if (r == null) { seen = true; break; }
                            known = true; if (r) { seen = true; break; }
                        }
                        if (seen) break;
                    }
                    if (known && !seen) return targets.get(0).substring(targets.get(0).lastIndexOf('/') + 1) + "." + methods.get(0).replaceAll("[(:].*", "") + " (its call to " + call.replaceAll("^L|;.*", "").replace('/', '.') + "." + call.replaceAll("^[^;]*;|\\(.*", "") + ")";
                }
            }
        }
        return null;
    }

    /** @return the @At(value = "INVOKE"/"INVOKE_ASSIGN", target = ...) of an injector, null if it hooks something else */
    @SuppressWarnings("unchecked")
    private static String invokeTarget(AnnotationNode injector, Map<String, Object> refs) {
        for (int i = 0; i + 1 < injector.values.size(); i += 2) {
            if (!"at".equals(injector.values.get(i))) continue;
            Object v = injector.values.get(i + 1);
            List<Object> ats = v instanceof List ? (List<Object>) v : Collections.singletonList(v);
            if (ats.size() != 1 || !(ats.get(0) instanceof AnnotationNode)) return null;
            AnnotationNode at = (AnnotationNode) ats.get(0);
            String value = null, target = null;
            if (at.values != null) for (int j = 0; j + 1 < at.values.size(); j += 2) {
                if ("value".equals(at.values.get(j))) value = String.valueOf(at.values.get(j + 1));
                if ("target".equals(at.values.get(j))) target = String.valueOf(at.values.get(j + 1));
            }
            if (target == null || !("INVOKE".equals(value) || "INVOKE_ASSIGN".equals(value))) return null;
            if (refs.get(target) instanceof String) target = (String) refs.get(target);
            target = target.replace(" ", "");
            return target.startsWith("L") && target.contains(";") && target.contains("(") ? target : null;
        }
        return null;
    }

    static String sanitize(String id) {
        String s = id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        if (s.isEmpty() || !Character.isLetter(s.charAt(0))) s = "m" + s;
        if (s.length() < 2) s = s + "_";
        return s.length() > 64 ? s.substring(0, 64) : s;
    }

    private static String str(Object o, String def) { return o == null ? def : String.valueOf(o); }
    private static String join(List<Object> l) { StringBuilder b = new StringBuilder(); for (Object o : l) b.append(b.length() == 0 ? "" : " || ").append(o); return b.toString(); }

    static Map<String, byte[]> readAll(ZipFile z) throws IOException {
        Map<String, byte[]> m = new LinkedHashMap<String, byte[]>();
        for (ZipEntry e : Collections.list(z.entries())) if (!e.isDirectory()) try (InputStream in = z.getInputStream(e)) { m.put(e.getName(), dev.keystone.loader.remap.JarRemapper.readAll(in)); }
        return m;
    }

    static Map<String, byte[]> readAll(byte[] jar) throws IOException {
        Map<String, byte[]> m = new LinkedHashMap<String, byte[]>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar))) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) if (!e.isDirectory()) m.put(e.getName(), dev.keystone.loader.remap.JarRemapper.readAll(in));
        }
        return m;
    }

    private static void writeJar(Map<String, byte[]> files, File target) throws IOException {
        target.getParentFile().mkdirs();
        java.nio.file.Path tmp = java.nio.file.Files.createTempFile(target.getParentFile().toPath(), target.getName() + ".", ".tmp");
        try {
            try (JarOutputStream jo = new JarOutputStream(new BufferedOutputStream(java.nio.file.Files.newOutputStream(tmp)))) {
                Set<String> dirs = new HashSet<String>();
                for (Map.Entry<String, byte[]> e : files.entrySet()) {
                    String n = e.getKey();
                    byte[] b = e.getValue();
                    if (n.equals("META-INF/MANIFEST.MF")) { // drop per-entry digests of signed jars
                        Manifest mf = new Manifest(new ByteArrayInputStream(b)); mf.getEntries().clear();
                        ByteArrayOutputStream bo = new ByteArrayOutputStream(); mf.write(bo); b = bo.toByteArray();
                    }
                    for (int i = n.indexOf('/'); i > 0; i = n.indexOf('/', i + 1)) { String d = n.substring(0, i + 1); if (dirs.add(d)) { jo.putNextEntry(new ZipEntry(d)); jo.closeEntry(); } }
                    jo.putNextEntry(new ZipEntry(n)); jo.write(b); jo.closeEntry();
                }
            }
            moveAtomic(tmp, target);
        } finally { java.nio.file.Files.deleteIfExists(tmp); }
    }

    static String sha256(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            byte[] b = new byte[65536]; int k;
            while ((k = in.read(b)) > 0) d.update(b, 0, k);
            StringBuilder s = new StringBuilder(); for (byte x : d.digest()) s.append(String.format("%02x", x));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }
}
