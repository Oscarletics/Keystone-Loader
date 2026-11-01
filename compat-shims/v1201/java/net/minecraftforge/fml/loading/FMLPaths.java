package net.minecraftforge.fml.loading;

import java.nio.file.*;
public enum FMLPaths {
    GAMEDIR(""), MODSDIR("mods"), CONFIGDIR("config"), FMLCONFIG("config/fml.toml");
    private final String rel;
    FMLPaths(String rel) { this.rel = rel; }
    public Path get() { Path p = Paths.get(".").toAbsolutePath().normalize(); Path r = rel.isEmpty() ? p : p.resolve(rel); if (this == CONFIGDIR) r.toFile().mkdirs(); return r; }
    public Path relative() { return Paths.get(rel); }
}
