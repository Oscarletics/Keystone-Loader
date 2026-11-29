package net.neoforged.fml.loading;

/** Versions of the running game and loader (FML 12 shape: no separate FML version). */
public record VersionInfo(String neoForgeVersion, String mcVersion, String neoFormVersion) {
    public String mcAndNeoFormVersion() { return mcVersion + "-" + neoFormVersion; }
}
