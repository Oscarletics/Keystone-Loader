package dev.keystone.loader.config;

import dev.keystone.api.config.ConfigSpec;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * The loader's own {@code config/keystone.toml}. One file, loaded once, shared by every loader
 * setting (local crash reports, Python support) so saving one key cannot drop another.
 */
public final class KeystoneConfig {
    /** Opt-in local crash reports. Default off. */
    public static final String CRASH_REPORTS = "crashReports.local";
    /** Python mods and the GraalPy runtime. Default on. */
    public static final String PYTHON = "python.enabled";

    private static Path gameDir;
    private static ConfigFile config;
    private static boolean installed;
    private static Throwable loadProblem;

    private KeystoneConfig() {}

    /**
     * Loads (or creates) {@code config/keystone.toml}. Later calls do nothing.
     * Never throws; {@link #loadProblem()} is set when the file cannot be read.
     * @param dir the game directory
     */
    public static synchronized void install(Path dir) {
        if (installed) return;
        installed = true;
        gameDir = dir.toAbsolutePath().normalize();
        loadProblem = null;
        try {
            config = ConfigFile.load(configFile(gameDir), spec());
        } catch (Throwable t) {
            config = null;
            loadProblem = t;
        }
    }

    /** @return the spec for {@code config/keystone.toml}, in declaration order */
    public static ConfigSpec spec() {
        ConfigSpec s = new ConfigSpec();
        s.bool(CRASH_REPORTS, false, "Save a local Keystone crash report (keystone/crash-reports/) whenever the game crashes. "
                + "Off by default. Reports stay on this computer; Keystone never uploads them.");
        s.bool(PYTHON, true, "Run Python mods (py: entrypoints) and start the Python runtime. On by default. "
                + "Turn off and restart the game to skip Python mods without downloading the runtime.");
        return s;
    }

    /**
     * @param dir game directory
     * @return {@code <config>/keystone.toml}, honouring {@code -Dkeystone.configDir}
     */
    public static Path configFile(Path dir) {
        String cfg = System.getProperty("keystone.configDir");
        Path c = cfg != null ? Paths.get(cfg) : dir.resolve("config");
        if (!c.isAbsolute()) c = dir.resolve(c);
        return c.resolve("keystone.toml");
    }

    /** @return the failure from the last {@link #install}, or null */
    public static synchronized Throwable loadProblem() { return loadProblem; }

    /** @return true when the config file was loaded */
    public static synchronized boolean readable() {
        if (!installed) install(Paths.get(""));
        return config != null;
    }

    /**
     * @param key a boolean key in {@link #spec()}
     * @param fallback used when the file could not be read, or the value is missing
     * @return the stored flag
     */
    public static synchronized boolean flag(String key, boolean fallback) {
        if (!installed) install(Paths.get(""));
        return readFlag(key, fallback);
    }

    /**
     * Like {@link #flag(String, boolean)} but never creates or loads a file. Discovery uses this so a
     * scan does not write {@code config/keystone.toml} as a side effect. The launcher loads the config first.
     * @param key a boolean key in {@link #spec()}
     * @param fallback used when nothing has been loaded, the file failed to load, or the key is missing
     * @return the stored flag
     */
    public static synchronized boolean flagIfLoaded(String key, boolean fallback) {
        if (!installed || config == null) return fallback;
        return readFlag(key, fallback);
    }

    private static boolean readFlag(String key, boolean fallback) {
        if (config == null) return fallback;
        Boolean b = config.get(boolKey(key));
        return b == null ? fallback : b.booleanValue();
    }

    /**
     * Saves a boolean key. The caller must have confirmed {@link #readable()}.
     * @param key a boolean key in {@link #spec()}
     * @param on new value
     */
    public static synchronized void setFlag(String key, boolean on) {
        if (!installed) install(Paths.get(""));
        if (config == null) throw new IllegalStateException("Could not open " + configFile(gameDir == null ? Paths.get("") : gameDir));
        config.set(boolKey(key), on);
    }

    private static ConfigSpec.Key<Boolean> boolKey(String key) {
        for (ConfigSpec.Key<?> k : spec().keys()) if (k.path().equals(key)) {
            @SuppressWarnings("unchecked") ConfigSpec.Key<Boolean> b = (ConfigSpec.Key<Boolean>) k;
            return b;
        }
        throw new IllegalStateException(key);
    }

    /** For tests: forgets the loaded file so the next call reloads. {@code dir == null} only clears. */
    public static synchronized void resetForTests(Path dir) {
        installed = false;
        config = null;
        gameDir = null;
        loadProblem = null;
        if (dir != null) install(dir);
    }
}
