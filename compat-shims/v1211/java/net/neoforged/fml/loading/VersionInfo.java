package net.neoforged.fml.loading;

/** Versions of the running game and loader. */
public record VersionInfo(String neoForgeVersion, String fmlVersion, String mcVersion, String neoFormVersion) {
    public String mcAndNeoFormVersion() { return mcVersion + "-" + neoFormVersion; }
}
