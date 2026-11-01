package dev.keystone.loader.discovery;

import dev.keystone.manifest.LoadCheck;
import dev.keystone.manifest.ManifestParser;
import dev.keystone.manifest.ModManifest;
import dev.keystone.manifest.Problem;
import dev.keystone.loader.KeystoneLoader;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Finds mod jars in the mods folder, parses their manifests and runs the load checks. */
public final class ModDiscovery {
    /** A mod that will load. */
    public static final class Candidate {
        private final File jar; private final ModManifest manifest; private final LoadCheck.Outcome outcome;
        Candidate(File j, ModManifest m, LoadCheck.Outcome o) { jar = j; manifest = m; outcome = o; }
        /** @return the jar */ public File jar() { return jar; }
        /** @return the manifest */ public ModManifest manifest() { return manifest; }
        /** @return load-check outcome */ public LoadCheck.Outcome outcome() { return outcome; }
    }

    /** Discovery result. */
    public static final class Result {
        private final List<Candidate> mods = new ArrayList<Candidate>();
        private final List<String> fatal = new ArrayList<String>();
        private final List<String> warnings = new ArrayList<String>();
        /** @return mods that will load */ public List<Candidate> mods() { return mods; }
        /** @return errors that stop the game */ public List<String> fatal() { return fatal; }
        /** @return warnings */ public List<String> warnings() { return warnings; }
        /** @return jars to put on the game class path */
        public List<File> jars() { List<File> r = new ArrayList<File>(); for (Candidate c : mods) r.add(c.jar); return r; }
        /** Prints the report (the in-game error screen comes later). */
        public void printReport() {
            for (String w : warnings) KeystoneLoader.log("WARNING: " + w);
            for (String e : fatal) KeystoneLoader.log("ERROR: " + e);
            StringBuilder b = new StringBuilder();
            for (Candidate c : mods) b.append(b.length() == 0 ? "" : ", ").append(c.manifest.id()).append(' ').append(c.manifest.version());
            KeystoneLoader.log("Loading " + mods.size() + " mod(s)" + (mods.isEmpty() ? "" : ": " + b));
        }
    }

    private ModDiscovery() {}

    /**
     * @param modsDir folder to scan (created if missing)
     * @param gameVersion running game version
     * @param apiVersion API version the adapter implements
     * @param modules API modules the adapter provides
     * @return result
     * @throws IOException on read failure
     */
    public static Result scan(File modsDir, String gameVersion, String apiVersion, Set<String> modules) throws IOException {
        Result r = new Result();
        if (!modsDir.isDirectory() && !modsDir.mkdirs()) throw new IOException("Cannot create " + modsDir);
        File[] files = modsDir.listFiles((d, n) -> n.endsWith(".jar"));
        if (files == null) return r;
        Arrays.sort(files);
        Map<String, ModManifest> byId = new LinkedHashMap<String, ModManifest>();
        Map<String, File> jarOf = new HashMap<String, File>();
        for (File f : files) {
            try (ZipFile zip = new ZipFile(f)) {
                ZipEntry e = zip.getEntry(ManifestParser.FILE_NAME);
                if (e == null) {
                    if (zip.getEntry("META-INF/mods.toml") != null || zip.getEntry("META-INF/neoforge.mods.toml") != null)
                        r.warnings.add(f.getName() + " is a Forge/NeoForge mod; compatibility mode is not built yet, so it was skipped.");
                    else if (zip.getEntry("fabric.mod.json") != null)
                        r.warnings.add(f.getName() + " is a Fabric mod; Fabric support is planned for later, so it was skipped.");
                    else r.warnings.add(f.getName() + " is not a Keystone mod (no keystone.mod.json); skipped.");
                    continue;
                }
                try (Reader rd = new InputStreamReader(zip.getInputStream(e), StandardCharsets.UTF_8)) {
                    ManifestParser.Result pr = ManifestParser.parse(rd);
                    for (Problem p : pr.problems()) (p.severity() == Problem.Severity.ERROR ? r.fatal : r.warnings).add(f.getName() + ": " + p);
                    if (pr.manifest() == null) continue;
                    ModManifest m = pr.manifest();
                    if (byId.containsKey(m.id())) { r.fatal.add("Mod id '" + m.id() + "' is in both " + jarOf.get(m.id()).getName() + " and " + f.getName() + "; remove one."); continue; }
                    byId.put(m.id(), m); jarOf.put(m.id(), f);
                }
            }
        }
        Map<String, String> installed = new HashMap<String, String>();
        for (ModManifest m : byId.values()) installed.put(m.id(), m.version());
        installed.put("minecraft", gameVersion);
        installed.put("keystone", apiVersion);
        for (ModManifest m : byId.values()) {
            LoadCheck.Outcome o = LoadCheck.check(m, gameVersion, apiVersion, modules, installed);
            for (Problem p : o.problems()) (p.severity() == Problem.Severity.ERROR ? r.fatal : r.warnings).add(p.message());
            if (o.canLoad()) r.mods.add(new Candidate(jarOf.get(m.id()), m, o));
        }
        return r;
    }
}
