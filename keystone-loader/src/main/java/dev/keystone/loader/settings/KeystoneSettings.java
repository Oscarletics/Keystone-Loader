package dev.keystone.loader.settings;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.compat.CompatSupport;
import dev.keystone.loader.compat.ConvertedMod;
import dev.keystone.loader.crash.LocalCrashReports;
import dev.keystone.loader.discovery.ModDiscovery;
import dev.keystone.loader.python.PythonSupport;
import dev.keystone.loader.remap.GameRemapper;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Backing logic for the in-game <b>Keystone Settings</b> screen (alpha roadmap: "Keystone settings screen").
 * The version adapters only draw the screen; values and actions live here so they can be unit tested:
 * <ul>
 *   <li><b>Privacy &amp; Diagnostics:</b> the Python support toggle ({@link PythonSupport}), and the local crash reports toggle and export ({@link LocalCrashReports}).</li>
 *   <li><b>Compatibility Cache:</b> stats of the conversion cache ({@code <cache>/converted}) and clearing it.</li>
 *   <li><b>Mods &amp; Info:</b> Keystone and Minecraft versions, loaded mod counts, local-only update status.</li>
 * </ul>
 * Everything is strictly local: nothing here opens a network connection or uploads anything.
 */
public final class KeystoneSettings {
    private KeystoneSettings() {}

    /** Outcome of a settings action, for the screen's status line. */
    public static final class Result {
        /** True when the action succeeded. */ public final boolean ok;
        /** Player-facing message. */ public final String message;
        Result(boolean ok, String message) { this.ok = ok; this.message = message; }
    }

    // ------------------------------------------------------------------ privacy & diagnostics

    /** @return true if Python mods are allowed to load (default on) */
    public static boolean pythonEnabled() { return PythonSupport.enabled(); }

    /** @return label for the Python support toggle, showing the current state */
    public static String pythonToggleLabel() { return PythonSupport.toggleLabel(); }

    /**
     * Toggles Python support and saves it. The running game does not pick this up until the next launch.
     * @return outcome; the message says to restart
     */
    public static Result togglePython() {
        PythonSupport.Result r = PythonSupport.toggle();
        return new Result(r.ok, r.message);
    }

    /** @return the note under the Python toggle: default on, and a restart is required */
    public static String pythonNote() {
        return "Restart the game after changing this. While off, Python mods are not loaded (no packs, not in the mods list) and the Python runtime is not downloaded.";
    }

    /** @return true if local crash reports are on */
    public static boolean crashReportsEnabled() { return LocalCrashReports.enabled(); }

    /** @return label for the crash reports toggle, showing the current state */
    public static String crashToggleLabel() { return LocalCrashReports.toggleLabel(); }

    /** @return toggles local crash reports and returns the outcome */
    public static Result toggleCrashReports() {
        LocalCrashReports.Result r = LocalCrashReports.toggle();
        return new Result(r.ok, r.message);
    }

    /** @return exports the latest local crash report; the message holds the exact path on success */
    public static Result exportCrashReport() {
        LocalCrashReports.Result r = LocalCrashReports.exportLatest();
        return new Result(r.ok, r.message);
    }

    /** @return short status of local crash reports */
    public static String crashStatusLine() {
        int n = LocalCrashReports.reports().size();
        return (LocalCrashReports.enabled() ? "On" : "Off (default)") + " - " + n + " saved report" + (n == 1 ? "" : "s")
                + " in " + tildify(LocalCrashReports.reportsDir());
    }

    /** @return the privacy note shown on the screen */
    public static String privacyNote() {
        return "Strictly local: crash reports and settings stay on this computer. Keystone uploads nothing and sends no telemetry.";
    }

    // ------------------------------------------------------------------ compatibility cache

    /** Stats of the conversion cache. */
    public static final class CacheStats {
        /** The conversion cache folder. */ public final Path dir;
        /** Cached converted mod jars (top-level entries, one per converted mod jar and game version). */ public final int entries;
        /** Cached files in the folder (jars, metadata, nested jars; lock files not counted). */ public final int files;
        /** Total size in bytes. */ public final long bytes;
        CacheStats(Path dir, int entries, int files, long bytes) { this.dir = dir; this.entries = entries; this.files = files; this.bytes = bytes; }
    }

    /** @return the conversion cache folder: {@code converted} inside the Keystone cache ({@code -Dkeystone.cacheDir}, default {@code ~/.keystone/cache}) */
    public static Path conversionCacheDir() {
        return GameRemapper.cacheDir().toPath().toAbsolutePath().normalize().resolve("converted");
    }

    /**
     * Reads the conversion cache. Never throws.
     * @return current stats (all zero when the folder does not exist)
     */
    public static CacheStats cacheStats() { return cacheStats(conversionCacheDir()); }

    static CacheStats cacheStats(Path dir) {
        int entries = 0, files = 0; long bytes = 0;
        if (Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)) {
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir)) {
                for (Path p : ds) {
                    if (!Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)) continue;
                    if (p.getFileName().toString().endsWith(".lock")) continue; // lock files are not cache content
                    files++;
                    try { bytes += Files.size(p); } catch (IOException ignored) { }
                    if (isTopLevelEntry(p.getFileName().toString())) entries++;
                }
            } catch (IOException ignored) { }
        }
        return new CacheStats(dir, entries, files, bytes);
    }

    /** Top-level converted mod jars are named {@code <hash>-<mc>-<side>-f<format>-<shim>.jar}; nested jars are not. */
    static boolean isTopLevelEntry(String name) {
        return name.endsWith(".jar") && name.matches("[0-9a-f]{24}-.+-(client|server)-f\\d+-[0-9a-f]+\\.jar");
    }

    /** @return one-line summary of the conversion cache for the screen */
    public static String cacheSummary() {
        CacheStats s = cacheStats();
        if (!Files.isDirectory(s.dir)) return "Empty: no converted mods cached yet (" + tildify(s.dir) + ")";
        return s.entries + " cached mod conversion" + (s.entries == 1 ? "" : "s") + ", " + s.files + " file" + (s.files == 1 ? "" : "s")
                + ", " + humanSize(s.bytes) + " in " + tildify(s.dir);
    }

    /**
     * Deletes the cached converted mod jars and their metadata in {@code <cache>/converted}, so converted mods are
     * rebuilt on the next launch. Only regular files directly inside that folder are removed: lock files, sub-folders,
     * symbolic links, and everything else in the Keystone cache (mappings, remapped game jars, Python runtime) stay.
     * Never throws.
     * @return outcome with the number of files removed and space freed
     */
    public static Result clearCache() { return clearCache(conversionCacheDir()); }

    static Result clearCache(Path dir) {
        if (!Files.exists(dir, LinkOption.NOFOLLOW_LINKS)) return new Result(true, "Compatibility cache is already empty.");
        if (!Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS))
            return new Result(false, "Not cleared: " + tildify(dir) + " is not a folder.");
        int removed = 0, failed = 0, keptLocks = 0; long freed = 0;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir)) {
            for (Path p : ds) {
                if (!Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)) continue; // sub-folders and symlinks stay
                String n = p.getFileName().toString();
                if (n.endsWith(".lock")) { keptLocks++; continue; }
                long size = 0;
                try { size = Files.size(p); } catch (IOException ignored) { }
                try {
                    if (Files.deleteIfExists(p)) { removed++; freed += size; }
                } catch (IOException e) { failed++; }
            }
        } catch (IOException e) {
            return new Result(false, "Could not read the compatibility cache: " + e);
        }
        String msg = "Cleared " + removed + " cached file" + (removed == 1 ? "" : "s") + " (" + humanSize(freed)
                + "). Converted mods are rebuilt on the next launch.";
        if (failed > 0) msg = "Cleared " + removed + " file" + (removed == 1 ? "" : "s") + "; " + failed
                + " could not be removed (in use by another game instance?). Try again after closing other instances.";
        KeystoneLoader.log("Keystone Settings: " + msg + (keptLocks > 0 ? " (" + keptLocks + " lock file(s) kept)" : ""));
        return new Result(failed == 0, msg);
    }

    // ------------------------------------------------------------------ mods & info

    /**
     * @param minecraftVersion the running Minecraft version (from the adapter)
     * @return lines for the Mods &amp; Info section
     */
    public static List<String> infoLines(String minecraftVersion) {
        List<String> out = new ArrayList<String>();
        out.add("Keystone " + KeystoneLoader.VERSION + " (API " + KeystoneLoader.API_VERSION + ") on Minecraft " + minecraftVersion);
        int nativeMods = 0;
        for (ModDiscovery.Candidate c : KeystoneLoader.mods()) if (c.manifest() != null) nativeMods++;
        int converted = 0, convertedBad = 0;
        for (ConvertedMod cm : CompatSupport.all()) {
            if (cm.status == ConvertedMod.Status.CONVERTED || cm.status == ConvertedMod.Status.WARNINGS) converted++; else convertedBad++;
        }
        int failures = KeystoneLoader.failures().size();
        out.add("Loaded mods: " + nativeMods + " native Keystone, " + converted + " converted Fabric/Forge/NeoForge"
                + (convertedBad > 0 ? " (" + convertedBad + " not loaded)" : "")
                + (failures > 0 ? "; " + failures + " loading problem" + (failures == 1 ? "" : "s") : ""));
        out.add("Java " + System.getProperty("java.version") + " on " + System.getProperty("os.name"));
        out.add(updateStatus());
        return out;
    }

    /** @return local-only update status; Keystone does not check for updates online */
    public static String updateStatus() {
        return "Updates: not checked online (Keystone makes no network requests); new versions come from the Keystone releases page.";
    }

    // ------------------------------------------------------------------ helpers

    /** @return a readable size such as "1.8 GB" */
    public static String humanSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double v = bytes; String[] u = {"KB", "MB", "GB", "TB"}; int i = -1;
        do { v /= 1024; i++; } while (v >= 1024 && i < u.length - 1);
        return String.format(Locale.ROOT, v >= 100 ? "%.0f %s" : "%.1f %s", v, u[i]);
    }

    /** @return the path with the user's home folder written as ~ */
    public static String tildify(Path p) {
        String s = p.toAbsolutePath().normalize().toString();
        String home = System.getProperty("user.home");
        if (home != null && !home.isEmpty()) {
            String h = new File(home).toPath().toAbsolutePath().normalize().toString();
            if (s.equals(h)) return "~";
            if (s.startsWith(h + File.separator)) return "~" + s.substring(h.length());
        }
        return s;
    }
}
