package dev.keystone.loader;

import dev.keystone.api.ModContext;
import dev.keystone.api.ModInitializer;
import dev.keystone.loader.discovery.ModDiscovery;
import dev.keystone.manifest.ModManifest;

import java.util.*;
import java.util.function.Function;

/** Global loader state, shared between the launcher and the version adapter. */
public final class KeystoneLoader {
    /** Loader version. */
    public static final String VERSION = "0.1.0-SNAPSHOT";
    /** API version implemented by phase-2 adapters. */
    public static final String API_VERSION = "0.1.0";
    /** API modules phase-2 adapters provide. */
    public static final Set<String> DEFAULT_MODULES = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "core", "events", "world", "blocks", "items", "entities", "config", "commands", "networking")));

    private static ClassLoader gameLoader;
    private static String gameVersion;
    private static ModDiscovery.Result mods;
    private static boolean initialized;

    private KeystoneLoader() {}

    /**
     * Called once by the launcher.
     * @param loader the game class loader
     * @param version game version
     * @param discovered discovered mods
     */
    public static synchronized void setup(ClassLoader loader, String version, ModDiscovery.Result discovered) {
        gameLoader = loader; gameVersion = version; mods = discovered;
        dev.keystone.api.Mods.install(new ModsProvider());
        dev.keystone.api.event.SimpleEventBus.setFailureSink((event, listener, error) ->
                dev.keystone.loader.failure.HandlerGuard.onFailure(event, listener, error));
    }

    /** @return game version */ public static String gameVersion() { return gameVersion; }
    /** @return the game class loader (null before setup) */ public static ClassLoader gameLoader() { return gameLoader; }
    /** @return discovered mods (empty before setup) */
    public static List<ModDiscovery.Candidate> mods() { return mods == null ? Collections.<ModDiscovery.Candidate>emptyList() : mods.mods(); }

    /**
     * Runs every mod's {@code main} entrypoint. Called by the adapter at the right point in the
     * game's startup; safe to call more than once (later calls do nothing).
     * @param contexts builds each mod's context
     */
    public static synchronized void initMods(Function<ModManifest, ModContext> contexts) {
        if (initialized) return;
        initialized = true;
        for (ModDiscovery.Candidate c : mods()) {
            ModManifest m = c.manifest();
            String entry = m.entrypoints().get("main");
            if (entry == null) continue;
            try {
                if (dev.keystone.loader.python.PythonSupport.isPython(entry)) {
                    if (dev.keystone.loader.python.PythonSupport.skipEntrypoint(entry)) {
                        log(dev.keystone.loader.python.PythonSupport.skipMessage(m.name(), m.id(), m.version(), entry));
                        continue;
                    }
                    runPython(c, entry, contexts.apply(m));
                    log("Initialized " + m.name() + " (" + m.id() + " " + m.version() + ", Python)");
                    continue;
                }
                Object o = Class.forName(entry, true, gameLoader).getDeclaredConstructor().newInstance();
                if (!(o instanceof ModInitializer)) throw new IllegalStateException(entry + " does not implement ModInitializer");
                ((ModInitializer) o).init(contexts.apply(m));
                log("Initialized " + m.name() + " (" + m.id() + " " + m.version() + ")");
            } catch (Throwable t) {
                fail(m, "initialize", t);
            }
        }
        dev.keystone.loader.compat.CompatSupport.runPhase("main");
        if ("server".equals(System.getProperty("keystone.side"))) dev.keystone.loader.compat.CompatSupport.runPhase("server");
        dev.keystone.loader.compat.CompatSupport.writeReport();
    }

    private static void runPython(ModDiscovery.Candidate c, String entry, ModContext ctx) throws Exception {
        long t0 = System.nanoTime();
        dev.keystone.loader.python.PythonSupport.host(gameLoader).run(c.manifest().id(), c.jar(), entry.substring(3), ctx);
        log(c.manifest().id() + ": " + entry + " ran in " + (System.nanoTime() - t0) / 1000000 + " ms");
    }

    private static boolean clientInitialized;

    /**
     * Runs every mod's {@code client} entrypoint ({@link dev.keystone.api.ClientModInitializer}).
     * Called by the adapter once the game client exists; later calls do nothing.
     * @param contexts builds each mod's context
     */
    public static synchronized void initClientMods(Function<ModManifest, ModContext> contexts) {
        if (clientInitialized) return;
        clientInitialized = true;
        for (ModDiscovery.Candidate c : mods()) {
            ModManifest m = c.manifest();
            String entry = m.entrypoints().get("client");
            if (entry == null) continue;
            try {
                if (dev.keystone.loader.python.PythonSupport.isPython(entry)) {
                    if (dev.keystone.loader.python.PythonSupport.skipEntrypoint(entry)) {
                        log(dev.keystone.loader.python.PythonSupport.skipMessage(m.name(), m.id(), m.version(), entry));
                        continue;
                    }
                    runPython(c, entry, contexts.apply(m));
                    log("Initialized client side of " + m.name() + " (" + m.id() + ", Python)");
                    continue;
                }
                Object o = Class.forName(entry, true, gameLoader).getDeclaredConstructor().newInstance();
                if (!(o instanceof dev.keystone.api.ClientModInitializer)) throw new IllegalStateException(entry + " does not implement ClientModInitializer");
                ((dev.keystone.api.ClientModInitializer) o).initClient(contexts.apply(m));
                log("Initialized client side of " + m.name() + " (" + m.id() + ")");
            } catch (Throwable t) {
                fail(m, "initialize its client side", t);
            }
        }
        dev.keystone.loader.compat.CompatSupport.runPhase("client");
    }

    /** @param msg message for the console (before the game's logger exists) */
    /** A mod that failed to load or initialize. */
    public static final class Failure {
        private final String modId, modName, phase; private final Throwable error;
        Failure(String id, String name, String phase, Throwable error) { this.modId = id; this.modName = name; this.phase = phase; this.error = error; }
        /** @return mod id (or the jar name for discovery errors) */ public String modId() { return modId; }
        /** @return display name */ public String modName() { return modName; }
        /** @return what failed, e.g. "initialize" */ public String phase() { return phase; }
        /** @return cause, or null for discovery problems */ public Throwable error() { return error; }
        /** @return one-line reason for players */
        public String reason() {
            if (error == null) return phase;
            Throwable root = error;
            while (root.getCause() != null && root.getCause() != root) root = root.getCause();
            String msg = root.getMessage();
            return "failed to " + phase + ": " + root.getClass().getSimpleName() + (msg == null ? "" : ": " + msg);
        }
    }
    private static final List<Failure> failures = new java.util.concurrent.CopyOnWriteArrayList<Failure>();
    private static java.io.File lastReport;

    /** @return mods that failed (discovery problems and init exceptions) */
    public static List<Failure> failures() { return Collections.unmodifiableList(failures); }
    /** @return the report written for the failures, or null */
    public static java.io.File lastReport() { return lastReport; }

    /**
     * Records a discovery problem (bad manifest, missing dependency...).
     * @param what player-facing message
     */
    public static void addDiscoveryProblem(String what) { failures.add(new Failure("", "Mod loading", what, null)); }

    private static void fail(ModManifest m, String phase, Throwable t) { compatFailure(m.id(), m.name(), m.version(), phase, t); }

    /**
     * Records a mod failure (used for native and converted mods).
     * @param id mod id @param name display name @param version version @param phase what failed @param t cause
     */
    public static void compatFailure(String id, String name, String version, String phase, Throwable t) {
        dev.keystone.loader.failure.HandlerGuard.rethrowIfFatal(t);
        Failure f = new Failure(id, name, phase, t);
        failures.add(f);
        String ver = version == null || version.isEmpty() ? "" : " " + version;
        logError("Skipping " + name + " (" + id + ver + "): " + f.reason() + ". Other mods will still load.");
        java.io.StringWriter sw = new java.io.StringWriter();
        t.printStackTrace(new java.io.PrintWriter(sw));
        logError(sw.toString());
        writeReport();
    }

    /**
     * Writes {@code crash-reports/keystone-} plus the time (or under {@code -Dkeystone.reportDir}) with every failure and stack trace.
     * @return the file, or null if it could not be written
     */
    public static synchronized java.io.File writeReport() {
        java.io.File dir = reportDir();
        java.io.File f = new java.io.File(dir, "keystone-" + new java.text.SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date()) + ".txt");
        StringBuilder b = new StringBuilder("---- Keystone mod loading report ----\n");
        b.append("Keystone ").append(VERSION).append(", Minecraft ").append(gameVersion).append(", Java ").append(System.getProperty("java.version")).append("\n\n");
        b.append("Mods found:\n");
        for (ModDiscovery.Candidate c : mods()) b.append("  ").append(c.manifest().id()).append(' ').append(c.manifest().version()).append("  (").append(c.jar().getName()).append(")\n");
        b.append("\nProblems:\n");
        for (Failure x : failures) {
            b.append("\n* ").append(x.modName()).append(x.modId().isEmpty() ? "" : " (" + x.modId() + ")").append(": ").append(x.reason()).append('\n');
            if (x.error() != null) { java.io.StringWriter sw = new java.io.StringWriter(); x.error().printStackTrace(new java.io.PrintWriter(sw)); b.append(sw); }
        }
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) throw new java.io.IOException("cannot create " + dir);
            java.nio.file.Files.write(f.toPath(), b.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            lastReport = f;
            log("Wrote " + f.getPath());
            return f;
        } catch (java.io.IOException e) {
            log("Could not write the report: " + e);
            return null;
        }
    }

    /** @return directory for mod-loading reports ({@code -Dkeystone.reportDir}, or {@code crash-reports}) */
    static java.io.File reportDir() {
        String p = System.getProperty("keystone.reportDir");
        return p == null || p.isEmpty() ? new java.io.File("crash-reports") : new java.io.File(p);
    }

    /** For tests: clears loaded mods, init flags and recorded failures. */
    public static synchronized void resetForTests() {
        initialized = false;
        clientInitialized = false;
        failures.clear();
        lastReport = null;
        mods = null;
        gameLoader = null;
        gameVersion = null;
        dev.keystone.api.event.SimpleEventBus.setFailureSink(null);
        dev.keystone.loader.crash.ModAttribution.resetForTests();
        dev.keystone.loader.failure.HandlerGuard.resetForTests();
    }

    private static volatile Object slf4j;

    /** @param msg message (goes to the game's log once the game class loader exists) */
    public static void log(String msg) { emit("info", msg); }

    /** @param msg error message */
    public static void logError(String msg) { emit("error", msg); }

    private static void emit(String level, String msg) {
        Object l = slf4j;
        if (l == null && gameLoader != null) {
            try {
                l = slf4j = Class.forName("org.slf4j.LoggerFactory", true, gameLoader).getMethod("getLogger", String.class).invoke(null, "Keystone");
            } catch (Throwable ignored) { /* game has no slf4j: stdout */ }
        }
        if (l != null) {
            try { l.getClass().getMethod(level, String.class).invoke(l, msg); return; } catch (Throwable ignored) { }
        }
        System.out.println("[Keystone] " + msg);
    }
}
