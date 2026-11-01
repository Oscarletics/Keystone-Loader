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
    }

    /** @return game version */ public static String gameVersion() { return gameVersion; }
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
            if (entry == null) { if (m.entrypoints().containsKey("python")) log(m.id() + ": Python entrypoints need the phase-4 runtime; skipped."); continue; }
            try {
                Object o = Class.forName(entry, true, gameLoader).getDeclaredConstructor().newInstance();
                if (!(o instanceof ModInitializer)) throw new IllegalStateException(entry + " does not implement ModInitializer");
                ((ModInitializer) o).init(contexts.apply(m));
                log("Initialized " + m.name() + " (" + m.id() + " " + m.version() + ")");
            } catch (Throwable t) {
                throw new RuntimeException("Mod " + m.name() + " (" + m.id() + ") failed to initialize: " + t, t);
            }
        }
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
                Object o = Class.forName(entry, true, gameLoader).getDeclaredConstructor().newInstance();
                if (!(o instanceof dev.keystone.api.ClientModInitializer)) throw new IllegalStateException(entry + " does not implement ClientModInitializer");
                ((dev.keystone.api.ClientModInitializer) o).initClient(contexts.apply(m));
                log("Initialized client side of " + m.name() + " (" + m.id() + ")");
            } catch (Throwable t) {
                throw new RuntimeException("Mod " + m.name() + " (" + m.id() + ") failed to initialize its client side: " + t, t);
            }
        }
    }

    /** @param msg message for the console (before the game's logger exists) */
    public static void log(String msg) { System.out.println("[Keystone] " + msg); }
}
