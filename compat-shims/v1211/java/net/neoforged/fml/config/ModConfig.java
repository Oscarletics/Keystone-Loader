package net.neoforged.fml.config;

import net.neoforged.fml.ModContainer;
/** A registered config file. */
public class ModConfig {
    public enum Type { COMMON, CLIENT, SERVER, STARTUP; public String extension() { return name().toLowerCase(java.util.Locale.ROOT); } } // not26x
    //26x public enum Type { LOCAL, CLIENT, SYNCED, STARTUP; public String extension() { return name().toLowerCase(java.util.Locale.ROOT); } }
    private final Type type; private final IConfigSpec spec; private final ModContainer container; private final String fileName;
    public ModConfig(Type type, IConfigSpec spec, ModContainer container, String fileName) { this.type = type; this.spec = spec; this.container = container; this.fileName = fileName; }
    public ModConfig(Type type, IConfigSpec spec, ModContainer container) { this(type, spec, container, container.getModId() + "-" + type.extension() + ".toml"); }
    public Type getType() { return type; }
    public String getFileName() { return fileName; }
    public IConfigSpec getSpec() { return spec; }
    public String getModId() { return container.getModId(); }
    public java.nio.file.Path getFullPath() { return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve(fileName); }
}
