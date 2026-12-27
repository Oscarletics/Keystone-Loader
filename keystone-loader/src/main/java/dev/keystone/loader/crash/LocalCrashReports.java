package dev.keystone.loader.crash;

import dev.keystone.api.config.ConfigSpec;
import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.compat.CompatSupport;
import dev.keystone.loader.compat.ConvertedMod;
import dev.keystone.loader.config.ConfigFile;
import dev.keystone.loader.discovery.ModDiscovery;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Local crash reports (alpha roadmap: "Local crash reports"). Strictly local and opt-in:
 * <ul>
 *   <li>The setting {@code crashReports.local} in {@code config/keystone.toml} is {@code false} by default.
 *       While it is off nothing is captured and no report folder is created.</li>
 *   <li>While it is on, every crash report the game saves ({@code net.minecraft.CrashReport.saveToFile}, on the
 *       client and on servers) and every crash that escapes the game's main method is written as a structured
 *       report under {@code keystone/crash-reports/} in the game directory.</li>
 *   <li>The in-game "Export crash report" button copies the latest report to {@code keystone/crash-reports/export/}
 *       and shows the exact path.</li>
 * </ul>
 * Nothing here opens a network connection; reports never leave the machine. Paths under the user's home
 * directory are written as {@code ~}.
 */
public final class LocalCrashReports {
    /** Config key holding the opt-in flag. */
    public static final String KEY = "crashReports.local";
    /** Report file prefix. */
    static final String PREFIX = "keystone-crash-";
    private static final int KEEP = 50;

    private static Path gameDir;
    private static ConfigFile config;
    private static boolean installed;
    private static final Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
    private static final Set<Throwable> blamed = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
    private static Path lastWritten;

    private LocalCrashReports() {}

    /** Result of {@link #exportLatest()} or {@link #setEnabled(boolean)}. */
    public static final class Result {
        /** True when the action succeeded. */ public final boolean ok;
        /** Player-facing message (includes the exact local path on success). */ public final String message;
        /** The file involved, or null. */ public final Path file;
        Result(boolean ok, String message, Path file) { this.ok = ok; this.message = message; this.file = file; }
    }

    /** A crash to describe. */
    public static final class Crash {
        /** Short kind, e.g. "game crash". */ public String kind = "game crash";
        /** Game crash title, if any. */ public String title;
        /** The throwable, if any. */ public Throwable error;
        /** The game's own crash report file, if any. */ public Path gameReport;
        /** Extra text from the game's crash report (details), if any. */ public String details;
        /** Mod named from the stack trace, or null when it could not be determined. */ public String blamedMod;
    }

    // ------------------------------------------------------------------ lifecycle

    /**
     * Loads the setting from {@code <gameDir>/config/keystone.toml} (created with the default, off, if missing).
     * Called once by the launcher before the game starts. Never throws.
     * @param dir the game directory (the process working directory)
     */
    public static synchronized void install(Path dir) {
        if (installed) return;
        installed = true;
        gameDir = dir.toAbsolutePath().normalize();
        try {
            config = ConfigFile.load(configFile(gameDir), spec());
        } catch (Throwable t) {
            config = null;
            KeystoneLoader.log("Local crash reports: could not read the Keystone config (" + t + "); staying off");
        }
        if (enabled()) KeystoneLoader.log("Local crash reports: on (saving to " + reportsDir() + ")");
    }

    static ConfigSpec spec() {
        ConfigSpec s = new ConfigSpec();
        s.bool(KEY, false, "Save a local Keystone crash report (keystone/crash-reports/) whenever the game crashes. "
                + "Off by default. Reports stay on this computer; Keystone never uploads them.");
        return s;
    }

    static Path configFile(Path dir) {
        String cfg = System.getProperty("keystone.configDir");
        Path c = cfg != null ? Paths.get(cfg) : dir.resolve("config");
        if (!c.isAbsolute()) c = dir.resolve(c);
        return c.resolve("keystone.toml");
    }

    private static synchronized Path dir() {
        if (gameDir == null) gameDir = Paths.get("").toAbsolutePath().normalize();
        return gameDir;
    }

    /** @return folder holding Keystone's local crash reports */
    public static Path reportsDir() { return dir().resolve("keystone").resolve("crash-reports"); }

    /** @return true if the player opted in */
    public static synchronized boolean enabled() {
        if (!installed) install(Paths.get(""));
        if (config == null) return false;
        Boolean b = config.get(boolKey());
        return b != null && b;
    }

    private static ConfigSpec.Key<Boolean> boolKey() {
        for (ConfigSpec.Key<?> k : spec().keys()) if (k.path().equals(KEY)) {
            @SuppressWarnings("unchecked") ConfigSpec.Key<Boolean> b = (ConfigSpec.Key<Boolean>) k;
            return b;
        }
        throw new IllegalStateException(KEY);
    }

    /**
     * Turns local crash reports on or off and saves the setting.
     * @param on new value
     * @return outcome for the screen
     */
    public static synchronized Result setEnabled(boolean on) {
        enabled();
        if (config == null) return new Result(false, "Could not open " + configFile(dir()), null);
        try {
            config.set(boolKey(), on);
            return new Result(true, on ? "Local crash reports: on. Saved locally only, nothing is uploaded."
                    : "Local crash reports: off. No new reports will be saved.", configFile(dir()));
        } catch (Throwable t) {
            return new Result(false, "Could not save the setting: " + t, null);
        }
    }

    /** @return toggles the setting and returns the outcome */
    public static Result toggle() { return setEnabled(!enabled()); }

    /** @return label for the toggle button, showing the current state */
    public static String toggleLabel() { return "Local crash reports: " + (enabled() ? "On" : "Off"); }

    // ------------------------------------------------------------------ capture

    /**
     * Called from the game's {@code CrashReport.saveToFile} (injected by {@link CrashReportTransformer}).
     * Never throws.
     * @param crashReport the game's {@code net.minecraft.CrashReport}
     */
    public static void onGameCrashReport(Object crashReport) {
        try {
            if (crashReport == null) return;
            Object ex = call(crashReport, "getException");
            Throwable error = ex instanceof Throwable ? (Throwable) ex : null;
            String who = blame(error);
            if (!enabled()) return;
            synchronized (seen) { if (!seen.add(crashReport)) return; }
            Crash c = new Crash();
            c.kind = "game crash";
            c.title = str(call(crashReport, "getTitle"));
            c.error = error;
            c.blamedMod = who;
            Object sf = call(crashReport, "getSaveFile");
            if (sf instanceof Path) c.gameReport = (Path) sf;
            else if (sf instanceof File) c.gameReport = ((File) sf).toPath();
            try { c.details = str(call(crashReport, "getDetails")); } catch (Throwable ignored) { }
            write(c);
        } catch (Throwable t) {
            try { KeystoneLoader.log("Local crash reports: could not save a report (" + t + ")"); } catch (Throwable ignored) { }
        }
    }

    /**
     * Records a crash that escaped the game's main method (startup failures). Never throws.
     * @param t the throwable
     */
    public static void onLaunchCrash(Throwable t) {
        try {
            if (t instanceof InvocationTargetException && t.getCause() != null) t = t.getCause();
            String who = blame(t);
            if (!enabled()) return;
            synchronized (seen) {
                for (Object o : seen) {
                    Object ex = call(o, "getException");
                    if (ex == t) return; // already captured through the game's crash report
                }
                if (!seen.add(t)) return;
            }
            Crash c = new Crash();
            c.kind = "crash while starting or running the game";
            c.error = t;
            c.blamedMod = who;
            write(c);
        } catch (Throwable ignored) { }
    }

    /**
     * Logs the mod that owns a frame on {@code error}, once per throwable.
     * @param error the crash
     * @return the description, or null when no loaded mod appears in the trace
     */
    private static String blame(Throwable error) {
        try {
            ModAttribution.Hit hit = ModAttribution.of(error);
            if (hit == null) return null;
            String text = hit.describe();
            synchronized (blamed) { if (error != null && !blamed.add(error)) return text; }
            KeystoneLoader.logError("Crash attributed to mod " + text);
            return text;
        } catch (Throwable ignored) { return null; }
    }

    private static Object call(Object o, String m) {
        if (o == null) return null;
        try { Method mm = o.getClass().getMethod(m); mm.setAccessible(true); return mm.invoke(o); }
        catch (Throwable t) { return null; }
    }
    private static String str(Object o) { return o == null ? null : String.valueOf(o); }

    /**
     * Writes a report if opted in.
     * @param c the crash
     * @return the file, or null if disabled or not writable
     */
    public static synchronized Path write(Crash c) {
        if (!enabled()) return null;
        Path out = reportsDir();
        try {
            Files.createDirectories(out);
            String stamp = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());
            Path f = out.resolve(PREFIX + stamp + ".txt");
            for (int i = 2; Files.exists(f); i++) f = out.resolve(PREFIX + stamp + "-" + i + ".txt");
            Files.write(f, sanitize(render(c)).getBytes(StandardCharsets.UTF_8));
            lastWritten = f;
            prune(out);
            KeystoneLoader.log("Local crash report saved: " + f + " (local only)");
            return f;
        } catch (Throwable t) {
            KeystoneLoader.log("Local crash reports: could not write to " + out + " (" + t + ")");
            return null;
        }
    }

    static String render(Crash c) {
        StringBuilder b = new StringBuilder();
        b.append("---- Keystone local crash report ----\n");
        b.append("Saved locally by Keystone because local crash reports are turned on. Nothing was uploaded.\n\n");
        b.append("Time: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z").format(new Date())).append('\n');
        b.append("Kind: ").append(c.kind).append('\n');
        if (c.title != null) b.append("Crash: ").append(c.title).append('\n');
        b.append("Keystone: ").append(KeystoneLoader.VERSION).append(" (API ").append(KeystoneLoader.API_VERSION).append(")\n");
        b.append("Minecraft: ").append(KeystoneLoader.gameVersion()).append('\n');
        b.append("Side: ").append(System.getProperty("keystone.side", "unknown")).append('\n');
        b.append("Java: ").append(System.getProperty("java.version")).append(" (").append(System.getProperty("java.vendor")).append(")\n");
        b.append("OS: ").append(System.getProperty("os.name")).append(' ').append(System.getProperty("os.version"))
                .append(" (").append(System.getProperty("os.arch")).append(")\n");
        b.append("Game directory: ").append(dir()).append('\n');
        if (c.gameReport != null) b.append("Game crash report: ").append(c.gameReport.toAbsolutePath()).append('\n');

        List<ModDiscovery.Candidate> mods = KeystoneLoader.mods();
        List<ConvertedMod> conv = CompatSupport.all();
        Set<String> convertedIds = new java.util.HashSet<String>();
        for (ConvertedMod m : conv) if (m.id != null) convertedIds.add(m.id);
        b.append("\n-- Native Keystone mods (").append(countNative(mods, convertedIds)).append(") --\n");
        for (ModDiscovery.Candidate m : mods) {
            if (convertedIds.contains(m.manifest().id())) continue;
            b.append("  ").append(m.manifest().id()).append(' ').append(m.manifest().version())
                    .append("  (").append(m.jar().getName()).append(")\n");
        }
        b.append("\n-- Converted Fabric/Forge/NeoForge mods (").append(conv.size()).append(") --\n");
        for (ConvertedMod m : conv) {
            b.append("  ").append(m.id == null ? "?" : m.id).append(' ').append(m.version == null ? "" : m.version)
                    .append("  [").append(m.loader).append(", ").append(m.status).append(']')
                    .append(m.source == null ? "" : "  (" + m.source.getName() + ")");
            if (m.reason != null && !m.reason.isEmpty()) b.append("  - ").append(m.reason);
            b.append('\n');
        }

        b.append("\n-- Compatibility warnings and errors --\n");
        int n = 0;
        for (ConvertedMod m : conv) {
            for (String w : m.warnings) { b.append("  [warn] ").append(m.id).append(": ").append(w).append('\n'); n++; }
            for (String u : m.unmappable) { b.append("  [missing] ").append(m.id).append(": ").append(u).append('\n'); n++; }
            if (m.status == ConvertedMod.Status.BLOCKED) { b.append("  [blocked] ").append(m.id).append(": ").append(m.reason).append('\n'); n++; }
        }
        if (n == 0) b.append("  (none)\n");

        b.append("\n-- Mod loading problems --\n");
        if (KeystoneLoader.failures().isEmpty()) b.append("  (none)\n");
        for (KeystoneLoader.Failure f : KeystoneLoader.failures())
            b.append("  ").append(f.modName()).append(f.modId().isEmpty() ? "" : " (" + f.modId() + ")").append(": ").append(f.reason()).append('\n');

        b.append("\n-- Likely responsible mod --\n");
        if (c.blamedMod != null && !c.blamedMod.isEmpty()) b.append("  ").append(c.blamedMod).append('\n');
        else b.append("  (could not be determined from the stack trace)\n");

        b.append("\n-- Stack trace --\n");
        if (c.error != null) {
            StringWriter sw = new StringWriter();
            c.error.printStackTrace(new PrintWriter(sw));
            b.append(sw);
        } else b.append(c.title == null ? "(no exception available)\n" : c.title + "\n");

        if (c.details != null && !c.details.trim().isEmpty())
            b.append("\n-- Game crash report details --\n").append(c.details.endsWith("\n") ? c.details : c.details + "\n");
        return b.toString();
    }

    private static int countNative(List<ModDiscovery.Candidate> mods, Set<String> converted) {
        int n = 0;
        for (ModDiscovery.Candidate m : mods) if (!converted.contains(m.manifest().id())) n++;
        return n;
    }

    /** Replaces the user's home directory with {@code ~}. */
    static String sanitize(String s) {
        String home = System.getProperty("user.home");
        if (home == null || home.length() < 2) return s;
        s = s.replace(home, "~");
        String alt = home.replace('\\', '/');
        if (!alt.equals(home)) s = s.replace(alt, "~");
        return s;
    }

    private static void prune(Path out) {
        List<Path> all = list(out);
        for (int i = KEEP; i < all.size(); i++) try { Files.deleteIfExists(all.get(i)); } catch (IOException ignored) { }
    }

    // ------------------------------------------------------------------ export

    /** @return Keystone's local crash reports, newest first */
    public static List<Path> reports() { return list(reportsDir()); }

    private static List<Path> list(Path out) {
        List<Path> r = new ArrayList<Path>();
        if (!Files.isDirectory(out)) return r;
        try (java.nio.file.DirectoryStream<Path> ds = Files.newDirectoryStream(out, PREFIX + "*.txt")) {
            for (Path p : ds) if (Files.isRegularFile(p)) r.add(p);
        } catch (IOException ignored) { }
        Collections.sort(r, new java.util.Comparator<Path>() {
            @Override public int compare(Path a, Path b) {
                int c = b.getFileName().toString().compareTo(a.getFileName().toString());
                return c;
            }
        });
        return r;
    }

    /** @return the newest local crash report, or null */
    public static Path latest() {
        List<Path> r = reports();
        if (lastWritten != null && Files.isRegularFile(lastWritten) && !r.contains(lastWritten)) return lastWritten;
        return r.isEmpty() ? null : r.get(0);
    }

    /**
     * Copies the latest local crash report to {@code keystone/crash-reports/export/keystone-crash-report-latest.txt}.
     * Never throws.
     * @return outcome; on success {@link Result#message} holds the exact path of the exported file
     */
    public static synchronized Result exportLatest() {
        try {
            Path latest = latest();
            if (latest == null) {
                return new Result(false, enabled()
                        ? "No local crash report yet. Reports are saved in " + reportsDir() + " when the game crashes."
                        : "No local crash report. Local crash reports are off; turn them on so crashes are saved.", null);
            }
            Path ex = reportsDir().resolve("export");
            Files.createDirectories(ex);
            Path dst = ex.resolve("keystone-crash-report-latest.txt");
            Files.copy(latest, dst, StandardCopyOption.REPLACE_EXISTING);
            return new Result(true, "Exported " + latest.getFileName() + " to " + dst.toAbsolutePath(), dst.toAbsolutePath());
        } catch (Throwable t) {
            return new Result(false, "Could not export the crash report: " + t, null);
        }
    }

    /** For tests: forgets the loaded config so the next call reloads from {@code dir}. */
    static synchronized void resetForTests(Path dir) {
        installed = false; config = null; gameDir = null; lastWritten = null;
        synchronized (seen) { seen.clear(); }
        synchronized (blamed) { blamed.clear(); }
        if (dir != null) install(dir);
    }
}
