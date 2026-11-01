package dev.keystone.checker;

import dev.keystone.manifest.DirectModule;
import dev.keystone.manifest.ManifestParser;
import dev.keystone.manifest.ModManifest;
import dev.keystone.manifest.Problem;
import org.objectweb.asm.ClassReader;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Checks a mod jar: the manifest is valid, API-only code never references Minecraft or other
 * loaders' classes, and shipped bytecode targets Java 8 so it loads on every game version.
 */
public final class JarChecker {
    /** Class-name prefixes that API-only code must not touch. */
    public static final List<String> FORBIDDEN = Collections.unmodifiableList(Arrays.asList(
            "net/minecraft/", "com/mojang/", "net/minecraftforge/", "net/neoforged/", "net/fabricmc/", "org/spongepowered/asm/"));
    /** Highest class-file major version allowed (52 = Java 8). */
    public static final int MAX_CLASS_VERSION = 52;

    private JarChecker() {}

    /**
     * @param jar the mod jar
     * @return all problems found (empty means OK)
     * @throws IOException if the jar cannot be read
     */
    public static List<Problem> check(File jar) throws IOException {
        List<Problem> out = new ArrayList<Problem>();
        try (ZipFile zip = new ZipFile(jar)) {
            ZipEntry me = zip.getEntry(ManifestParser.FILE_NAME);
            ModManifest manifest = null;
            if (me == null) out.add(new Problem(Problem.Severity.ERROR, "$", "No " + ManifestParser.FILE_NAME + " at the jar root"));
            else {
                try (Reader r = new InputStreamReader(zip.getInputStream(me), StandardCharsets.UTF_8)) {
                    ManifestParser.Result res = ManifestParser.parse(r);
                    out.addAll(res.problems());
                    manifest = res.manifest();
                }
            }
            if (manifest != null) for (Map.Entry<String, String> ep : manifest.entrypoints().entrySet()) {
                String v = ep.getValue();
                if (!v.startsWith("py:") || v.indexOf(':', 3) < 0) continue;
                String mod = "python/" + v.substring(3, v.indexOf(':', 3)).replace('.', '/');
                if (zip.getEntry(mod + ".py") == null && zip.getEntry(mod + "/__init__.py") == null)
                    out.add(new Problem(Problem.Severity.ERROR, "entrypoints." + ep.getKey(), "Python module for '" + v + "' not found: expected " + mod + ".py in the jar"));
            }
            List<String> directPkgs = new ArrayList<String>();
            if (manifest != null) for (DirectModule d : manifest.direct()) if (d.entry() != null) {
                int dot = d.entry().lastIndexOf('.');
                directPkgs.add(dot < 0 ? "" : d.entry().substring(0, dot + 1).replace('.', '/'));
            }
            // Mixin packages count as direct-access code too.
            List<String> mixinCfgs = new ArrayList<String>();
            if (manifest != null) {
                if (manifest.mixins() != null) mixinCfgs.add(manifest.mixins());
                for (DirectModule d : manifest.direct()) if (d.mixins() != null) mixinCfgs.add(d.mixins());
            }
            for (String cfg : mixinCfgs) {
                ZipEntry ce = zip.getEntry(cfg);
                if (ce == null) { out.add(new Problem(Problem.Severity.ERROR, cfg, "Mixin config '" + cfg + "' named in the manifest is not in the jar")); continue; }
                try (Reader r = new InputStreamReader(zip.getInputStream(ce), StandardCharsets.UTF_8)) {
                    com.google.gson.JsonObject o = com.google.gson.JsonParser.parseReader(r).getAsJsonObject();
                    if (o.has("package")) directPkgs.add(o.get("package").getAsString().replace('.', '/') + "/");
                    else out.add(new Problem(Problem.Severity.ERROR, cfg, "Mixin config has no 'package'"));
                } catch (RuntimeException ex) {
                    out.add(new Problem(Problem.Severity.ERROR, cfg, "Mixin config is not valid JSON: " + ex.getMessage()));
                }
            }
            boolean converted = manifest != null && manifest.mcVersion() != null;
            Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (!e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
                byte[] bytes;
                try (InputStream in = zip.getInputStream(e)) { bytes = readAll(in); }
                checkClass(e.getName(), bytes, directPkgs, converted, out);
            }
        }
        return out;
    }

    private static void checkClass(String file, byte[] bytes, List<String> directPkgs, boolean converted, List<Problem> out) {
        int major = ((bytes[6] & 0xFF) << 8) | (bytes[7] & 0xFF);
        if (major > MAX_CLASS_VERSION)
            out.add(new Problem(Problem.Severity.ERROR, file, "Compiled for Java " + (major - 44) + "; Keystone mods must target Java 8 (--release 8) to run on every game version"));
        ClassReader cr = new ClassReader(bytes);
        String name = cr.getClassName();
        for (String p : directPkgs) if (name.startsWith(p)) return; // direct-access code may use Minecraft classes
        if (converted) return;
        // Scan every UTF8 constant: covers class refs, field/method owners and descriptors, and signatures.
        final Set<String> hits = new TreeSet<String>();
        for (int i = 1; i < cr.getItemCount(); i++) {
            int off = cr.getItem(i);
            if (off == 0 || bytes[off - 1] != 1) continue; // 1 = CONSTANT_Utf8
            String u;
            try { u = new DataInputStream(new ByteArrayInputStream(bytes, off, bytes.length - off)).readUTF(); }
            catch (IOException ex) { continue; }
            for (String f : FORBIDDEN) {
                int at = u.startsWith(f) ? 0 : u.indexOf("L" + f) >= 0 ? u.indexOf("L" + f) + 1 : -1;
                if (at < 0) continue;
                int end = at;
                while (end < u.length() && ";<>()[".indexOf(u.charAt(end)) < 0) end++;
                hits.add(u.substring(at, end));
            }
        }
        for (String h : hits)
            out.add(new Problem(Problem.Severity.ERROR, file, "API-only code references " + h.replace('/', '.')
                    + "; move it into a direct-access module declared in the manifest, or use the Keystone API"));
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        return b.toByteArray();
    }
}
