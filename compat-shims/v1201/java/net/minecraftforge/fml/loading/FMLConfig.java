package net.minecraftforge.fml.loading;

/** fml.toml values (Keystone always uses the defaults). */
public class FMLConfig {
    public enum ConfigValue { EARLY_WINDOW_CONTROL, MAX_THREADS, VERSION_CHECK, DEFAULT_CONFIG_PATH, DISABLE_OPTIMIZED_DFU, EARLY_WINDOW_PROVIDER, EARLY_WINDOW_WIDTH, EARLY_WINDOW_HEIGHT, EARLY_WINDOW_FBSCALE, EARLY_WINDOW_MAXIMIZED, EARLY_WINDOW_SKIP_GL_VERSIONS, EARLY_WINDOW_SQUIR, DEPENDENCY_OVERRIDES }
    public static String getConfigValue(ConfigValue v) { return v == ConfigValue.DEFAULT_CONFIG_PATH ? "defaultconfigs" : ""; }
    public static boolean getBoolConfigValue(ConfigValue v) { return v == ConfigValue.VERSION_CHECK; }
    public static int getIntConfigValue(ConfigValue v) { return v == ConfigValue.MAX_THREADS ? Runtime.getRuntime().availableProcessors() : 0; }
    public static String defaultConfigPath() { return "defaultconfigs"; }
}
