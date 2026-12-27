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
        private final List<String> skipped = new ArrayList<String>();
        /** @return mods that will load */ public List<Candidate> mods() { return mods; }
        /** @return errors that stop a dedicated server (missing dependency, wrong Minecraft version, duplicate id) */ public List<String> fatal() { return fatal; }
        /** @return warnings */ public List<String> warnings() { return warnings; }
        /**
         * Mods that were not loaded because the jar could not be read or the manifest was invalid.
         * The other mods still load.
         * @return skip messages, each naming the jar
         */
        public List<String> skipped() { return skipped; }
        /** @return jars to put on the game class path */
        public List<File> jars() { List<File> r = new ArrayList<File>(); for (Candidate c : mods) r.add(c.jar); return r; }
        /** Prints the report (the in-game error screen comes later). */
        public void printReport() {
            for (String w : warnings) KeystoneLoader.log("WARNING: " + w);
            for (String s : skipped) KeystoneLoader.log("SKIPPED: " + s);
            for (String e : fatal) KeystoneLoader.log("ERROR: " + e);
            StringBuilder b = new StringBuilder();
            for (Candidate c : mods) b.append(b.length() == 0 ? "" : ", ").append(c.manifest.id()).append(' ').append(c.manifest.version());
            String extra = skipped.isEmpty() ? "" : "; skipped " + skipped.size() + " broken mod(s)";
            KeystoneLoader.log("Loading " + mods.size() + " mod(s)" + (mods.isEmpty() ? "" : ": " + b) + extra);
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
        return scan(modsDir, gameVersion, apiVersion, modules, null);
    }

    /**
     * Like {@link #scan(File, String, String, Set)}, converting Fabric/Forge/NeoForge jars first.
     * @param modsDir folder to scan
     * @param gameVersion running Minecraft version
     * @param apiVersion Keystone API version
     * @param modules API modules the adapter provides
     * @param converter converts a foreign jar (may be null: foreign jars are skipped with a warning)
     * @return result
     * @throws IOException on read failure
     */
    public static Result scan(File modsDir, String gameVersion, String apiVersion, Set<String> modules,
                              java.util.function.Function<File, dev.keystone.loader.compat.ConvertedMod> converter) throws IOException {
        Result r = new Result();
        String safe = safeModeReason(modsDir);
        if (safe != null) { r.warnings.add(safe); return r; }
        if (!modsDir.isDirectory() && !modsDir.mkdirs()) throw new IOException("Cannot create " + modsDir);
        File[] listed = modsDir.listFiles((d, n) -> n.endsWith(".jar"));
        if (listed == null) return r;
        Arrays.sort(listed);
        List<File> files = new ArrayList<File>();
        Set<File> nested = new HashSet<File>();
        for (File f : listed) {
            try {
                if (converter != null && dev.keystone.loader.compat.ModConverter.detect(f) != null) {
                    dev.keystone.loader.compat.ConvertedMod c = converter.apply(f);
                    dev.keystone.loader.compat.CompatSupport.record(c);
                    addConverted(c, files, nested, r, false);
                } else files.add(f);
            } catch (RuntimeException ex) {
                r.skipped.add(f.getName() + " could not be read (" + detail(ex) + ") and was skipped.");
            }
        }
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
                    boolean manifestError = false;
                    for (Problem p : pr.problems()) {
                        if (p.severity() == Problem.Severity.ERROR) {
                            manifestError = true;
                            r.skipped.add(f.getName() + ": " + p + " The mod was skipped.");
                        } else r.warnings.add(f.getName() + ": " + p);
                    }
                    if (pr.manifest() == null || manifestError) {
                        if (!manifestError) r.skipped.add(f.getName() + " has an invalid keystone.mod.json and was skipped.");
                        continue;
                    }
                    ModManifest m = pr.manifest();
                    // Python off: drop the whole mod before it can satisfy dependencies or join the class path.
                    // Mod packs, the mods list and Mods.isLoaded all read this result, so leaving it out
                    // also drops its data pack and resource pack.
                    if (dev.keystone.loader.python.PythonSupport.unloadMod(m)) {
                        String prefix = f.getName() + ": ";
                        r.fatal.removeIf(s -> s.startsWith(prefix));
                        r.warnings.removeIf(s -> s.startsWith(prefix));
                        KeystoneLoader.log(dev.keystone.loader.python.PythonSupport.skipMessage(m.name(), m.id(), m.version()));
                        continue;
                    }
                    if (byId.containsKey(m.id())) {
                        // a library bundled inside another mod (jar-in-jar) that is also installed on its own, or bundled
                        // by two mods: like NeoForge/Fabric, keep the newest copy instead of refusing to start
                        if (nested.contains(f) || nested.contains(jarOf.get(m.id()))) {
                            if (newer(m.version(), byId.get(m.id()).version())) { byId.put(m.id(), m); jarOf.put(m.id(), f); }
                            continue;
                        }
                        r.fatal.add("Mod id '" + m.id() + "' is in both " + jarOf.get(m.id()).getName() + " and " + f.getName() + "; remove one."); continue;
                    }
                    byId.put(m.id(), m); jarOf.put(m.id(), f);
                }
            } catch (IOException ex) {
                r.skipped.add(f.getName() + " could not be read (" + detail(ex) + ") and was skipped.");
            } catch (RuntimeException ex) {
                r.skipped.add(f.getName() + " could not be read (" + detail(ex) + ") and was skipped.");
            }
        }
        Map<String, String> installed = new HashMap<String, String>();
        for (ModManifest m : byId.values()) { for (String alias : m.provides()) installed.put(alias, m.version()); installed.put(m.id(), m.version()); }
        installed.put("minecraft", gameVersion);
        installed.put("keystone", apiVersion);
        for (ModManifest m : byId.values()) {
            LoadCheck.Outcome o = LoadCheck.check(m, gameVersion, apiVersion, modules, installed);
            for (Problem p : o.problems()) (p.severity() == Problem.Severity.ERROR ? r.fatal : r.warnings).add(p.message());
            if (o.canLoad()) r.mods.add(new Candidate(jarOf.get(m.id()), m, o));
        }
        return r;
    }

    /**
     * Why mods should not be loaded, or null when they should.
     * {@code -Dkeystone.safeMode=true}, or a file named {@code keystone-safe-mode} in the game
     * directory or in the mods folder. The game directory is {@code -Dkeystone.gameDir} when that is
     * set (the launcher copies {@code --gameDir} into it), otherwise the folder that contains the mods
     * folder.
     * @param modsDir mods folder (may be null)
     * @return player-facing reason, or null
     */
    public static String safeModeReason(File modsDir) {
        if (Boolean.getBoolean("keystone.safeMode"))
            return "Safe mode is on (-Dkeystone.safeMode=true). No mods were loaded. Remove that flag to load mods again.";
        File inGame = new File(gameDirectory(modsDir), "keystone-safe-mode");
        if (inGame.isFile())
            return "Safe mode is on because " + inGame.getPath() + " exists. No mods were loaded. Delete that file to load mods again.";
        if (modsDir != null) {
            File inMods = new File(modsDir, "keystone-safe-mode");
            if (inMods.isFile())
                return "Safe mode is on because " + inMods.getPath() + " exists. No mods were loaded. Delete that file to load mods again.";
        }
        return null;
    }

    /**
     * Folder the game runs from. {@code --gameDir} wins when the launcher has copied it to
     * {@code keystone.gameDir}; otherwise the parent of the mods folder.
     * @param modsDir mods folder, or null
     * @return game directory
     */
    public static File gameDirectory(File modsDir) {
        String prop = System.getProperty("keystone.gameDir");
        if (prop != null && !prop.isEmpty()) return new File(prop);
        if (modsDir != null) {
            File parent = modsDir.getAbsoluteFile().getParentFile();
            if (parent != null) return parent;
        }
        return new File(System.getProperty("user.dir", "."));
    }

    private static String detail(Throwable t) {
        Throwable r = t;
        while (r.getCause() != null && r.getCause() != r) r = r.getCause();
        String m = r.getMessage();
        String n = r.getClass().getSimpleName();
        if (m == null || m.isEmpty()) return n;
        return n + ": " + m;
    }

    private static boolean newer(String a, String b) {
        try { return dev.keystone.manifest.Version.parse(a).compareTo(dev.keystone.manifest.Version.parse(b)) > 0; }
        catch (RuntimeException e) { return false; }
    }

    private static void addConverted(dev.keystone.loader.compat.ConvertedMod c, List<File> files, Set<File> nested, Result r, boolean isNested) {
        switch (c.status) {
            case CONVERTED: case WARNINGS:
                files.add(c.jar);
                if (isNested) nested.add(c.jar);
                for (dev.keystone.loader.compat.ConvertedMod n : c.nested) addConverted(n, files, nested, r, true);
                if (c.status == dev.keystone.loader.compat.ConvertedMod.Status.WARNINGS && !c.library)
                    r.warnings.add(c.source.getName() + " (" + c.loader + ") converted with " + (c.warnings.size() + c.unmappable.size()) + " warning(s); see logs/keystone-compat.txt.");
                break;
            case BLOCKED: r.warnings.add(c.source.getName() + " (" + c.loader + ") not loaded: " + c.reason); break;
            default: break;
        }
    }
}
